package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.Booking;
import com.ROOMIFY.Roomify.model.Payment;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.BookingRepository;
import com.ROOMIFY.Roomify.repository.PaymentRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Set<String> CASH_PROVIDERS = Set.of(
            "PAY IN HAND", "PAY IN HAND (CASH)", "PAY_IN_HAND", "PAY ON CHECK-IN", "CASH", "CASH_ON_ARRIVAL"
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

    private static String formatTzs(Double amount) {
        if (amount == null) return "0 TZS";
        long longVal = amount.longValue();
        return String.format(Locale.US, "%,d TZS", longVal);
    }

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    private static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiResponse<>(false, null, message));
    }

    /** Owner / dalali of the paid room, or an admin, may manage a payment. */
    private boolean canManagePayment(User user, Payment payment) {
        if (user == null) return false;
        if (currentUserService.isAdmin(user)) return true;
        if (payment.getOwnerId() != null && payment.getOwnerId().equals(user.getId())) return true;
        if (payment.getRoomId() != null) {
            Room room = roomRepository.findById(payment.getRoomId()).orElse(null);
            return currentUserService.canManageRoom(user, room);
        }
        return false;
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<Payment>> processPayment(@RequestBody Map<String, Object> payload) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        Object providerRaw = payload.getOrDefault("provider", "Pay in Hand (Cash)");
        String provider = providerRaw != null ? providerRaw.toString().trim() : "";
        String providerKey = provider.toUpperCase(Locale.ROOT);

        boolean isPayInHand = CASH_PROVIDERS.contains(providerKey);
        boolean isMobileMoney = MOBILE_MONEY_PROVIDERS.contains(providerKey)
                || providerKey.contains("M-PESA") || providerKey.contains("AIRTEL") || providerKey.contains("MIXX") || providerKey.contains("HALO") || providerKey.contains("AZAM") || providerKey.contains("TIGO");
        boolean isBank = BANK_PROVIDERS.contains(providerKey) || providerKey.contains("BANK");
        boolean isCard = CARD_PROVIDERS.contains(providerKey) || providerKey.contains("CARD");

        if (!isPayInHand && !isMobileMoney && !isBank && !isCard) {
            return error(HttpStatus.BAD_REQUEST, "Unsupported payment provider: " + provider);
        }

        Object phoneRaw = payload.get("phone");
        String phone = phoneRaw != null ? phoneRaw.toString().trim() : "";
        if (isMobileMoney && phone.isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Phone number is required for mobile money payment");
        }
        if (phone.isBlank()) {
            phone = isBank ? "BANK_TRANSFER" : (isCard ? "CARD_PAYMENT" : "CASH_IN_HAND");
        }

        Object bookingRaw = payload.get("bookingId");
        if (!(bookingRaw instanceof Number) || ((Number) bookingRaw).longValue() <= 0) {
            return error(HttpStatus.BAD_REQUEST, "A valid bookingId is required");
        }
        Long bookingId = ((Number) bookingRaw).longValue();

        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            return error(HttpStatus.NOT_FOUND, "Booking not found");
        }

        // Only the tenant who made the booking (or an admin) may pay for it.
        Long bookingUserId = booking.getUser() != null ? booking.getUser().getId() : null;
        if (!currentUserService.isSelfOrAdmin(currentUser, bookingUserId)) {
            return error(HttpStatus.FORBIDDEN, "You can only pay for your own bookings");
        }

        if (paymentRepository.findByBookingId(bookingId).isPresent()) {
            return error(HttpStatus.CONFLICT, "A payment has already been recorded for this booking");
        }

        Room room = booking.getRoom();
        Long roomId = room != null ? room.getId() : null;
        Long ownerId = room != null ? room.getPostedBy() : null;

        // Amount is always computed server-side from the booking; client-sent amounts are ignored.
        Double amount = booking.getTotalPrice();
        if ((amount == null || amount <= 0) && room != null) {
            amount = room.getPrice();
        }
        if (amount == null || amount <= 0) {
            return error(HttpStatus.BAD_REQUEST, "Unable to determine payment amount for this booking");
        }

        if (isPayInHand && "PENDING".equalsIgnoreCase(booking.getStatus())) {
            booking.setStatus("PENDING_CASH");
            booking.setUpdatedAt(LocalDateTime.now());
            bookingRepository.save(booking);
        }

        String referenceNo = "ROOMIFY-TZ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String formattedAmount = formatTzs(amount);

        String status;
        String message;

        if (isPayInHand) {
            status = "PENDING_CASH";
            message = "Ombi la malipo ya mkononi ya " + formattedAmount + " limerekodiwa. Utalipa fedha taslimu (Cash) kwa mwenye nyumba wakati wa kufika. Kumbukumbu: " + referenceNo;
        } else if (isBank) {
            status = "PENDING_BANK_TRANSFER";
            message = "Ombi la malipo ya Benki (Bank Transfer) la " + formattedAmount + " limerekodiwa. Tafadhali kamilisha malipo kwa NMB Account 20110048291 na Kumbukumbu: " + referenceNo;
        } else if (isCard) {
            status = "ESCROW_HELD";
            message = "Malipo ya Kadi (Card Payment) ya " + formattedAmount + " yamekamilishwa kikamilifu na kuhifadhiwa kwenye Roomify Escrow Account. Kumbukumbu: " + referenceNo;
        } else {
            status = "ESCROW_HELD";
            message = "STK Push imeanzishwa kwenda namba " + phone + ". Malipo ya " + formattedAmount + " yanahifadhiwa kwenye Roomify Escrow Account kwa usalama wa mpangaji. Kumbukumbu: " + referenceNo;
        }

        Payment payment = new Payment(
                bookingId,
                roomId,
                bookingUserId,
                ownerId,
                amount,
                provider,
                phone,
                referenceNo,
                status,
                message
        );

        Payment savedPayment = paymentRepository.save(payment);
        if (room != null && "AVAILABLE".equalsIgnoreCase(room.getStatus())) {
            room.setStatus("PENDING");
            room.setAvailable(false);
            room.setUpdatedAt(LocalDateTime.now());
            roomRepository.save(room);
        }
        String roomLabel = room != null && room.getTitle() != null ? room.getTitle() : "Property";
        notificationService.notifyPaymentEvent(
                bookingUserId,
                ownerId,
                savedPayment.getId(),
                roomId,
                "Payment Recorded (" + formatTzs(amount) + ")",
                "Your payment for '" + roomLabel + "' is " + status.replace("_", " ") + ". Ref: " + referenceNo,
                "New Payment Received (" + formatTzs(amount) + ")",
                "Payment submitted for '" + roomLabel + "' via " + provider + ". Ref: " + referenceNo
        );
        return ResponseEntity.ok(new ApiResponse<>(true, savedPayment, "Payment processed successfully"));
    }

    @PutMapping("/{paymentId}/confirm-cash")
    public ResponseEntity<ApiResponse<Payment>> confirmCashPayment(@PathVariable Long paymentId) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        Optional<Payment> paymentOpt = paymentRepository.findById(paymentId);
        if (paymentOpt.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Payment not found");
        }
        Payment payment = paymentOpt.get();

        if (!canManagePayment(currentUser, payment)) {
            return error(HttpStatus.FORBIDDEN, "Only the property owner can confirm this cash payment");
        }
        if (!"PENDING_CASH".equalsIgnoreCase(payment.getStatus())) {
            return error(HttpStatus.CONFLICT, "Only pending cash payments can be confirmed");
        }

        payment.setStatus("SUCCESS");
        payment.setMessage("Malipo ya mkononi (Cash) yamethibitishwa kupokelewa kikamilifu na mwenye nyumba.");
        payment.setUpdatedAt(LocalDateTime.now());
        Payment saved = paymentRepository.save(payment);

        if (payment.getBookingId() != null) {
            bookingRepository.findById(payment.getBookingId()).ifPresent(b -> {
                b.setStatus("CONFIRMED");
                b.setUpdatedAt(LocalDateTime.now());
                bookingRepository.save(b);
                Room bRoom = b.getRoom();
                if (bRoom != null) {
                    bRoom.setStatus("RENTED");
                    bRoom.setAvailable(false);
                    bRoom.setRentedAt(LocalDateTime.now());
                    bRoom.setUpdatedAt(LocalDateTime.now());
                    roomRepository.save(bRoom);
                }
            });
        }

        notificationService.notifyPaymentEvent(
                saved.getUserId(),
                saved.getOwnerId(),
                saved.getId(),
                saved.getRoomId(),
                "Cash Payment Confirmed",
                "Your cash payment of " + formatTzs(saved.getAmount()) + " was confirmed by the owner.",
                null,
                null
        );

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Cash payment confirmed successfully"));
    }

    @PutMapping("/{paymentId}/release-escrow")
    public ResponseEntity<ApiResponse<Payment>> releaseEscrowToOwner(@PathVariable Long paymentId) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }

        Optional<Payment> paymentOpt = paymentRepository.findById(paymentId);
        if (paymentOpt.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Payment not found");
        }
        Payment payment = paymentOpt.get();

        // Escrow is released by the paying tenant after inspection, or by an admin.
        if (!currentUserService.isSelfOrAdmin(currentUser, payment.getUserId())) {
            return error(HttpStatus.FORBIDDEN, "Only the paying tenant or an admin can release escrow funds");
        }
        if (!"ESCROW_HELD".equalsIgnoreCase(payment.getStatus())) {
            return error(HttpStatus.CONFLICT, "Only payments held in escrow can be released");
        }

        payment.setStatus("SUCCESS");
        payment.setMessage("Fedha za Escrow zimeachiliwa kwa mwenye nyumba baada ya mpangaji kukamilisha ukaguzi.");
        payment.setUpdatedAt(LocalDateTime.now());
        Payment saved = paymentRepository.save(payment);

        if (payment.getBookingId() != null) {
            bookingRepository.findById(payment.getBookingId()).ifPresent(b -> {
                b.setStatus("CHECKED_IN");
                b.setUpdatedAt(LocalDateTime.now());
                bookingRepository.save(b);
                Room bRoom = b.getRoom();
                if (bRoom != null) {
                    bRoom.setStatus("RENTED");
                    bRoom.setAvailable(false);
                    bRoom.setRentedAt(LocalDateTime.now());
                    bRoom.setUpdatedAt(LocalDateTime.now());
                    roomRepository.save(bRoom);
                }
            });
        }

        notificationService.notifyPaymentEvent(
                saved.getUserId(),
                saved.getOwnerId(),
                saved.getId(),
                saved.getRoomId(),
                "Check-In Complete",
                "Escrow funds (" + formatTzs(saved.getAmount()) + ") have been released to the host.",
                "Escrow Funds Released",
                formatTzs(saved.getAmount()) + " has been released to your account after tenant check-in."
        );

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Escrow funds released to host successfully"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<Payment>>> getUserPayments(@PathVariable Long userId) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, userId)) {
            return error(currentUser == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN, "Access denied");
        }
        List<Payment> payments = paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return ResponseEntity.ok(new ApiResponse<>(true, payments, "User payments retrieved"));
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<ApiResponse<List<Payment>>> getOwnerPayments(@PathVariable Long ownerId) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, ownerId)) {
            return error(currentUser == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN, "Access denied");
        }
        List<Payment> payments = paymentRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        return ResponseEntity.ok(new ApiResponse<>(true, payments, "Owner payments retrieved"));
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<ApiResponse<Payment>> getBookingPayment(@PathVariable Long bookingId) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Optional<Payment> payment = paymentRepository.findByBookingId(bookingId);
        if (payment.isEmpty()) {
            return ResponseEntity.ok(new ApiResponse<>(false, null, "No payment found for booking"));
        }
        Payment p = payment.get();
        if (!currentUserService.isSelfOrAdmin(currentUser, p.getUserId()) && !canManagePayment(currentUser, p)) {
            return error(HttpStatus.FORBIDDEN, "Access denied");
        }
        return ResponseEntity.ok(new ApiResponse<>(true, p, "Payment found"));
    }

    @GetMapping("/finances/{ownerId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOwnerFinances(@PathVariable Long ownerId) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isSelfOrAdmin(currentUser, ownerId)) {
            return error(currentUser == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN, "Access denied");
        }
        List<Payment> payments = paymentRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        double totalRevenue = payments.stream()
                .filter(p -> "SUCCESS".equalsIgnoreCase(p.getStatus()))
                .mapToDouble(p -> p.getAmount() != null ? p.getAmount() : 0.0)
                .sum();

        Map<String, Object> finances = new HashMap<>();
        finances.put("totalRevenue", totalRevenue);
        finances.put("completedPaymentsCount", payments.size());
        finances.put("recentPayments", payments);
        finances.put("currency", "TZS");

        return ResponseEntity.ok(new ApiResponse<>(true, finances, "Finances summary retrieved"));
    }
}
