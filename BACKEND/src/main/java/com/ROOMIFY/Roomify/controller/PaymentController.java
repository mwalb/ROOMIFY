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
            "M-PESA", "TIGO PESA", "AIRTEL MONEY", "TIGO_PESA", "AIRTEL_MONEY", "AIRTEL"
    );

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CurrentUserService currentUserService;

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
        boolean isMobileMoney = MOBILE_MONEY_PROVIDERS.contains(providerKey);

        // Fail closed: there is no card/bank gateway integration, so unknown providers are rejected
        // instead of being recorded as a successful payment.
        if (!isPayInHand && !isMobileMoney) {
            return error(HttpStatus.BAD_REQUEST, "Unsupported payment provider: " + provider);
        }

        Object phoneRaw = payload.get("phone");
        String phone = phoneRaw != null ? phoneRaw.toString().trim() : "";
        if (isMobileMoney && phone.isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "Phone number is required for mobile money payment");
        }
        if (phone.isBlank()) {
            phone = "CASH_IN_HAND";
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

        // Cash bookings wait for the owner to confirm receipt. Mobile money is held in escrow;
        // the booking itself stays PENDING until the owner accepts it (no auto-confirmation).
        if (isPayInHand && "PENDING".equalsIgnoreCase(booking.getStatus())) {
            booking.setStatus("PENDING_CASH");
            booking.setUpdatedAt(LocalDateTime.now());
            bookingRepository.save(booking);
        }

        String referenceNo = "ROOMIFY-TZ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String status = isPayInHand ? "PENDING_CASH" : "ESCROW_HELD";
        String message = isPayInHand
                ? "Ombi la malipo ya mkononi ya TZS " + amount.longValue() + " limerekodiwa. Utalipa fedha taslimu (Cash) kwa mwenye nyumba wakati wa kufika. Kumbukumbu: " + referenceNo
                : "STK Push imeanzishwa kwenda namba " + phone + ". Malipo ya TZS " + amount.longValue() + " yanahifadhiwa kwenye Roomify Escrow Account kwa usalama wa mpangaji. Kumbukumbu: " + referenceNo;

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
            });
        }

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
            });
        }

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
