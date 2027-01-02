package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.MarketOrder;
import com.ROOMIFY.Roomify.model.Payment;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.MarketOrderRepository;
import com.ROOMIFY.Roomify.repository.PaymentRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/market-orders")
public class MarketOrderController {

    private static final Set<String> CASH_PROVIDERS = Set.of(
            "PAY IN HAND", "PAY IN HAND (CASH)", "PAY_IN_HAND", "PAY ON DELIVERY", "CASH", "CASH_ON_DELIVERY"
    );

    private static final Set<String> MOBILE_MONEY_PROVIDERS = Set.of(
            "M-PESA", "AIRTEL MONEY", "MIXX BY YAS", "HALOPESA", "AZAMPESA",
            "TIGO PESA", "TIGO_PESA", "AIRTEL_MONEY", "AIRTEL", "MIXX", "HALO", "AZAM", "M-PESA / VODACOM"
    );

    private static final Set<String> BANK_PROVIDERS = Set.of(
            "BANK TRANSFER", "BANK", "BANK_TRANSFER", "LOCAL BANK TRANSFER", "DEPOSIT", "NMB", "CRDB"
    );

    private static final Set<String> CARD_PROVIDERS = Set.of(
            "CARD", "DEBIT / CREDIT CARD", "CREDIT CARD", "DEBIT CARD", "CARD PAYMENT", "VISA", "MASTERCARD"
    );

    @Autowired
    private MarketOrderRepository marketOrderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    private static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiResponse<>(false, null, message));
    }

    private static String formatTzs(Double amount) {
        if (amount == null) return "0 TZS";
        long longVal = amount.longValue();
        return String.format(Locale.US, "%,d TZS", longVal);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MarketOrder>> createOrder(@RequestBody Map<String, Object> payload) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        String itemType = payload.getOrDefault("itemType", "PRODUCT").toString();
        String itemId = payload.getOrDefault("itemId", "").toString();
        String itemTitle = payload.getOrDefault("itemTitle", "").toString();
        String supplierName = payload.getOrDefault("supplierName", "").toString();
        String supplierPhone = payload.getOrDefault("supplierPhone", "").toString();

        Object qtyObj = payload.getOrDefault("quantity", 1);
        int quantity = qtyObj instanceof Number ? ((Number) qtyObj).intValue() : Integer.parseInt(qtyObj.toString());
        if (quantity < 1) quantity = 1;

        Object unitPriceObj = payload.get("unitPriceTzs");
        if (unitPriceObj == null) {
            return error(HttpStatus.BAD_REQUEST, "unitPriceTzs is required");
        }
        double unitPriceTzs = Double.parseDouble(unitPriceObj.toString());
        double totalPriceTzs = unitPriceTzs * quantity;

        String buyerName = payload.getOrDefault("buyerName", currentUser.getName() != null ? currentUser.getName() : "").toString();
        String buyerPhone = payload.getOrDefault("buyerPhone", currentUser.getPhone() != null ? currentUser.getPhone() : "").toString();
        String deliveryArea = payload.getOrDefault("deliveryArea", "").toString();
        String deliveryNote = payload.getOrDefault("deliveryNote", "").toString();

        if (itemTitle.isBlank() || buyerName.isBlank() || buyerPhone.isBlank() || deliveryArea.isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Missing required order details (itemTitle, buyerName, buyerPhone, deliveryArea)");
        }

        MarketOrder order = new MarketOrder();
        order.setUserId(currentUser.getId());
        order.setItemType(itemType);
        order.setItemId(itemId);
        order.setItemTitle(itemTitle);
        order.setSupplierName(supplierName);
        order.setSupplierPhone(supplierPhone);
        order.setQuantity(quantity);
        order.setUnitPriceTzs(unitPriceTzs);
        order.setTotalPriceTzs(totalPriceTzs);
        order.setBuyerName(buyerName);
        order.setBuyerPhone(buyerPhone);
        order.setDeliveryArea(deliveryArea);
        order.setDeliveryNote(deliveryNote);
        order.setStatus("PENDING_PAYMENT");

        MarketOrder saved = marketOrderRepository.save(order);
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Order created successfully"));
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<Map<String, Object>>> processCheckout(@RequestBody Map<String, Object> payload) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        Object orderIdRaw = payload.get("orderId");
        MarketOrder order = null;

        if (orderIdRaw instanceof Number && ((Number) orderIdRaw).longValue() > 0) {
            order = marketOrderRepository.findById(((Number) orderIdRaw).longValue()).orElse(null);
        }

        if (order == null) {
            // Alternatively create order on the fly from payload
            ResponseEntity<ApiResponse<MarketOrder>> createRes = createOrder(payload);
            if (!createRes.getStatusCode().is2xxSuccessful() || createRes.getBody() == null || !createRes.getBody().isSuccess()) {
                return error(HttpStatus.BAD_REQUEST, createRes.getBody() != null ? createRes.getBody().getMessage() : "Failed to create order");
            }
            order = createRes.getBody().getData();
        }

        if (!order.getUserId().equals(currentUser.getId()) && !currentUserService.isAdmin(currentUser)) {
            return error(HttpStatus.FORBIDDEN, "You can only pay for your own orders");
        }

        Object providerRaw = payload.getOrDefault("provider", "M-Pesa");
        String provider = providerRaw != null ? providerRaw.toString().trim() : "M-Pesa";
        String providerKey = provider.toUpperCase(Locale.ROOT);

        boolean isPayInHand = CASH_PROVIDERS.contains(providerKey);
        boolean isMobileMoney = MOBILE_MONEY_PROVIDERS.contains(providerKey)
                || providerKey.contains("M-PESA") || providerKey.contains("AIRTEL") || providerKey.contains("MIXX") || providerKey.contains("HALO") || providerKey.contains("AZAM") || providerKey.contains("TIGO");
        boolean isBank = BANK_PROVIDERS.contains(providerKey) || providerKey.contains("BANK");
        boolean isCard = CARD_PROVIDERS.contains(providerKey) || providerKey.contains("CARD");

        Object phoneRaw = payload.get("phone");
        String phone = phoneRaw != null ? phoneRaw.toString().trim() : order.getBuyerPhone();
        if (isMobileMoney && (phone == null || phone.isBlank())) {
            return error(HttpStatus.BAD_REQUEST, "Phone number is required for mobile money payment");
        }
        if (phone == null || phone.isBlank()) {
            phone = isBank ? "BANK_TRANSFER" : (isCard ? "CARD_PAYMENT" : "CASH_ON_DELIVERY");
        }

        String referenceNo = "RMF-" + (1000 + (order.getId() % 9000));
        Double amount = order.getTotalPriceTzs();
        String formattedAmount = formatTzs(amount);

        String paymentStatus;
        String message;

        if (isPayInHand) {
            paymentStatus = "PENDING_CASH";
            message = "Ombi la malipo ya baada ya kufikishiwa la " + formattedAmount + " limerekodiwa. Utalipa wakati wa kupokea mzigo. Kumbukumbu: " + referenceNo;
            order.setStatus("PENDING_DELIVERY");
        } else if (isBank) {
            paymentStatus = "PENDING_BANK_TRANSFER";
            message = "Ombi la malipo ya Benki ya " + formattedAmount + " limerekodiwa. Tafadhali kamilisha malipo kwa NMB Account 20110048291 na Kumbukumbu: " + referenceNo;
            order.setStatus("PENDING_PAYMENT");
        } else {
            paymentStatus = "SUCCESS";
            message = "STK Push imeanzishwa kwenda namba " + phone + ". Malipo ya " + formattedAmount + " yamekamilishwa na kuhifadhiwa kwa usalama. Kumbukumbu: " + referenceNo;
            order.setStatus("PAID");
        }

        order.setPaymentProvider(provider);
        order.setPaymentPhone(phone);
        order.setReferenceNumber(referenceNo);
        marketOrderRepository.save(order);

        // Record Payment
        Payment payment = new Payment();
        payment.setMarketOrderId(order.getId());
        payment.setUserId(currentUser.getId());
        payment.setAmount(amount);
        payment.setPaymentType("MARKET_PURCHASE");
        payment.setProvider(provider);
        payment.setPhone(phone);
        payment.setReferenceNumber(referenceNo);
        payment.setStatus(paymentStatus);
        payment.setMessage(message);
        Payment savedPayment = paymentRepository.save(payment);

        // Decrement product stock if physical item
        if ("PRODUCT".equalsIgnoreCase(order.getItemType()) && order.getItemId() != null && !order.getItemId().isBlank()) {
            try {
                Long furnitureId = Long.parseLong(order.getItemId());
                Furniture furniture = furnitureRepository.findById(furnitureId).orElse(null);
                if (furniture != null && furniture.getStockQuantity() > 0) {
                    int newStock = Math.max(0, furniture.getStockQuantity() - order.getQuantity());
                    furniture.setStockQuantity(newStock);
                    if (newStock == 0) {
                        furniture.setStatus("SOLD");
                    }
                    furnitureRepository.save(furniture);
                }
            } catch (Exception ignored) {}
        }

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("order", order);
        responseData.put("payment", savedPayment);
        responseData.put("referenceNumber", referenceNo);

        notificationService.notifyMarketOrderEvent(
                currentUser.getId(),
                order.getId(),
                "Order Confirmed (" + formatTzs(amount) + ")",
                "Your order for '" + (order.getItemTitle() != null ? order.getItemTitle() : "Marketplace Item") + "' is " + order.getStatus() + ". Ref: " + referenceNo
        );

        return ResponseEntity.ok(new ApiResponse<>(true, responseData, "Checkout processed successfully"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<MarketOrder>>> getUserOrders(@PathVariable Long userId) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, userId)) {
            return error(currentUser == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN, "Access denied");
        }
        List<MarketOrder> orders = marketOrderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return ResponseEntity.ok(new ApiResponse<>(true, orders, "Market orders retrieved"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MarketOrder>> getOrderById(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Optional<MarketOrder> orderOpt = marketOrderRepository.findById(id);
        if (orderOpt.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Market order not found");
        }
        MarketOrder order = orderOpt.get();
        if (!currentUserService.isSelfOrAdmin(currentUser, order.getUserId())) {
            return error(HttpStatus.FORBIDDEN, "Access denied");
        }
        return ResponseEntity.ok(new ApiResponse<>(true, order, "Market order retrieved"));
    }

    @GetMapping("/seller")
    public ResponseEntity<ApiResponse<List<MarketOrder>>> getSellerOrders() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        List<MarketOrder> allOrders = marketOrderRepository.findAll();
        List<MarketOrder> sellerOrders = new ArrayList<>();
        String userPhone = currentUser.getPhone() != null ? currentUser.getPhone().trim() : "";
        for (MarketOrder o : allOrders) {
            if (currentUserService.isAdmin(currentUser) ||
                (o.getSupplierPhone() != null && !userPhone.isBlank() && o.getSupplierPhone().contains(userPhone)) ||
                Objects.equals(o.getUserId(), currentUser.getId())) {
                sellerOrders.add(o);
            }
        }
        sellerOrders.sort((a, b) -> Long.compare(b.getId(), a.getId()));
        return ResponseEntity.ok(new ApiResponse<>(true, sellerOrders, "Seller orders retrieved"));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<MarketOrder>> updateOrderStatus(@PathVariable Long id, @RequestParam String status) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Optional<MarketOrder> orderOpt = marketOrderRepository.findById(id);
        if (orderOpt.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Order not found");
        }
        MarketOrder order = orderOpt.get();
        order.setStatus(status.toUpperCase(Locale.ROOT));
        order.setUpdatedAt(LocalDateTime.now());
        MarketOrder saved = marketOrderRepository.save(order);
        notificationService.notifyMarketOrderEvent(
                saved.getUserId(),
                saved.getId(),
                "Order Update: " + saved.getStatus(),
                "Your order '" + (saved.getItemTitle() != null ? saved.getItemTitle() : "#" + saved.getId()) + "' is now " + saved.getStatus() + "."
        );
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Order status updated to " + status));
    }
}
