package com.agarly.backend.services;

import com.agarly.backend.dtos.*;
import com.agarly.backend.exceptions.PaymentConfigurationException;
import com.agarly.backend.exceptions.ResourceNotFoundException;
import com.agarly.backend.models.Booking;
import com.agarly.backend.models.Enums.BookingStatus;
import com.agarly.backend.models.Enums.PriceUnit;
import com.agarly.backend.models.Enums.TransactionStatus;
import com.agarly.backend.models.Enums.TransactionType;
import com.agarly.backend.models.Item;
import com.agarly.backend.models.SSE;
import com.agarly.backend.models.Transaction;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.BookingRepository;
import com.agarly.backend.repos.TransactionRepository;
import com.agarly.backend.repos.UserRepository;
import com.agarly.backend.services.payment.PaymentContext;
import com.agarly.backend.services.payment.PaymentResult;
import com.agarly.backend.services.payment.PaymentStrategy;
import com.agarly.backend.services.payment.PaymobClient;
import com.agarly.backend.services.payment.PaymobHmacVerifier;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final BigDecimal PLATFORM_FEE_RATE = new BigDecimal("0.05");
    private static final ZoneId CAIRO_ZONE = ZoneId.of("Africa/Cairo");

    private final EventService eventService;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final List<PaymentStrategy> paymentStrategies;
    private final PaymobClient paymobClient;
    private final PaymobHmacVerifier hmacVerifier;

    private Map<String, PaymentStrategy> strategyMap;

    @PostConstruct
    public void initStrategies() {
        strategyMap = paymentStrategies.stream()
                .collect(Collectors.toMap(PaymentStrategy::getProviderName, strategy -> strategy));
    }

    @Transactional
    public InitiatePaymentResponse initiatePayment(Long userId, InitiatePaymentRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getMethod() == null || request.getMethod().isBlank()) {
            throw new IllegalArgumentException("Payment method is required");
        }

        String method = request.getMethod().toUpperCase();
        PaymentStrategy strategy = strategyMap.get(method);
        if (strategy == null) {
            return InitiatePaymentResponse.builder()
                    .success(false)
                    .errorMessage("Unknown payment method: " + method)
                    .build();
        }

        Booking booking = null;
        BigDecimal amount;
        if (request.getBookingId() != null) {
            booking = bookingRepository.findById(request.getBookingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
            if (!booking.getBorrower().getId().equals(userId)) {
                throw new AccessDeniedException("You cannot pay for another user's booking");
            }
            if (booking.getStatus() != BookingStatus.AWAITING_PAYMENT) {
                throw new IllegalArgumentException("Booking is not awaiting payment");
            }
            // Never trust client-supplied price for bookings; recompute from item rate and duration.
            amount = calculateBookingTotal(booking);
        } else {
            if (request.getAmount() <= 0) {
                throw new IllegalArgumentException("Payment amount must be greater than zero");
            }
            amount = BigDecimal.valueOf(request.getAmount());
        }

        String authToken = null;
        String orderId = null;
        String paymentKey = null;

        if (!"INTERNAL_WALLET".equals(method)) {
            authToken = paymobClient.getAuthToken();
            orderId = paymobClient.createOrder(authToken, amount);
            paymentKey = paymobClient.getPaymentKey(user, authToken, orderId, amount, method);
        }

        PaymentContext context = PaymentContext.builder()
                .user(user)
                .amount(amount.doubleValue())
                .phoneNumber(request.getPhoneNumber())
                .bookingId(request.getBookingId())
                .description(request.getDescription())
                .authToken(authToken)
                .orderId(orderId)
                .paymentKey(paymentKey)
                .build();

        PaymentResult result = strategy.initiatePayment(context);

        Transaction tx = new Transaction();
        tx.setUser(user);
        tx.setAmount(amount);
        tx.setType(TransactionType.PAYMENT);
        tx.setDescription(request.getDescription());
        tx.setCreatedAt(LocalDateTime.now(CAIRO_ZONE));

        if ("INTERNAL_WALLET".equals(method)) {
            tx.setStatus(result.isSuccess() ? TransactionStatus.COMPLETED : TransactionStatus.FAILED);
            tx.setReferenceNumber((result.isSuccess() ? "WALLET-" : "FAILED-") + UUID.randomUUID());
        } else {
            tx.setStatus(TransactionStatus.PENDING);
            tx.setReferenceNumber("ORDER-" + orderId);
            if (result.getFawryReference() != null) {
                tx.setDescription((request.getDescription() != null ? request.getDescription() + " " : "")
                        + "(Fawry ref: " + result.getFawryReference() + ")");
            }
        }

        if (booking != null) {
            tx.setBooking(booking);
        }

        Transaction savedTx = transactionRepository.save(tx);

        if ("INTERNAL_WALLET".equals(method) && result.isSuccess()) {
            markBookingPendingAndNotifyOwner(savedTx.getBooking());
        }

        return InitiatePaymentResponse.builder()
                .success(result.isSuccess())
                .errorMessage(result.getErrorMessage())
                .method(method)
                .orderId(result.getOrderId())
                .paymentKey(result.getPaymentKey())
                .iframeId(result.getIframeId())
                .redirectUrl(result.getRedirectUrl())
                .fawryReference(result.getFawryReference())
                .build();
    }

    @Transactional
    public boolean handleWebhook(Map<String, Object> payload, String hmacHeader) {
        if (!hmacVerifier.verify(payload, hmacHeader)) {
            log.warn("Rejected Paymob webhook: invalid HMAC signature");
            return false;
        }

        if (!(payload.get("obj") instanceof Map<?, ?> obj)) {
            return false;
        }

        boolean success = Boolean.TRUE.equals(obj.get("success"))
                && !Boolean.TRUE.equals(obj.get("pending"))
                && !Boolean.TRUE.equals(obj.get("is_voided"))
                && !Boolean.TRUE.equals(obj.get("is_refunded"))
                && !Boolean.TRUE.equals(obj.get("error_occured"));
        String orderId = PaymobHmacVerifier.extractOrderId(obj);
        if (orderId.isBlank()) {
            return false;
        }

        return processTransaction(orderId, success, obj);
    }

    /**
     * Checks persisted transaction state instead of trusting unsigned redirect query params.
     */
    public boolean verifyPayment(Map<String, String> params) {
        String orderId = params.get("order");
        if (orderId == null || orderId.isBlank()) {
            orderId = params.get("id");
        }
        if (orderId == null || orderId.isBlank()) {
            return false;
        }

        return transactionRepository.findByReferenceNumber("ORDER-" + orderId)
                .map(tx -> tx.getStatus() == TransactionStatus.COMPLETED)
                .orElse(false);
    }

    private boolean processTransaction(String orderId, boolean success, Map<?, ?> obj) {
        Optional<Transaction> txOpt = transactionRepository.findByReferenceNumberForUpdate("ORDER-" + orderId);
        if (txOpt.isEmpty()) {
            log.warn("Paymob webhook referenced unknown order {}", orderId);
            return false;
        }

        Transaction tx = txOpt.get();
        // Idempotent: ignore duplicate webhooks after completion.
        if (tx.getStatus() == TransactionStatus.COMPLETED) {
            return true;
        }

        if (success) {
            Object currency = obj.get("currency");
            Object amountCents = obj.get("amount_cents");
            long expectedPiasters = PaymobClient.toPiasters(tx.getAmount());
            if (!"EGP".equalsIgnoreCase(String.valueOf(currency))
                    || amountCents == null
                    || !String.valueOf(expectedPiasters).equals(String.valueOf(amountCents))) {
                log.warn("Rejected Paymob webhook for order {}: amount/currency mismatch", orderId);
                return false;
            }
        }

        tx.setStatus(success ? TransactionStatus.COMPLETED : TransactionStatus.FAILED);
        tx.setUpdatedAt(LocalDateTime.now(CAIRO_ZONE));
        transactionRepository.save(tx);

        if (success) {
            markBookingPendingAndNotifyOwner(tx.getBooking());
        }
        return true;
    }

    BigDecimal calculateBookingTotal(Booking booking) {
        Item item = booking.getItem();
        if (item == null || item.getPricePerDay() == null) {
            throw new IllegalArgumentException("Booking item price is missing");
        }
        long units;
        if (item.getPriceUnit() == PriceUnit.HOUR && booking.getStartTime() != null && booking.getEndTime() != null) {
            LocalDateTime start = LocalDateTime.of(booking.getStartDate(), booking.getStartTime());
            LocalDateTime end = LocalDateTime.of(booking.getEndDate(), booking.getEndTime());
            units = Math.max(1, Duration.between(start, end).toHours());
        } else {
            units = Math.max(1, ChronoUnit.DAYS.between(booking.getStartDate(), booking.getEndDate()) + 1);
        }
        BigDecimal rentalFee = item.getPricePerDay().multiply(BigDecimal.valueOf(units));
        BigDecimal serviceFee = rentalFee.multiply(PLATFORM_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        return rentalFee.add(serviceFee);
    }

    private void markBookingPendingAndNotifyOwner(Booking booking) {
        if (booking == null || booking.getStatus() != BookingStatus.AWAITING_PAYMENT) {
            return;
        }
        booking.setStatus(BookingStatus.PENDING);
        bookingRepository.save(booking);

        if (booking.getItem() != null && booking.getItem().getOwner() != null) {
            String ownerUsername = booking.getItem().getOwner().getUsername();
            publishAfterCommit(new SSE("BOOKING_CREATED", List.of(ownerUsername)));
        }
    }

    private void publishAfterCommit(SSE event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventService.publishEvent(event);
                }
            });
        } else {
            eventService.publishEvent(event);
        }
    }

    @Transactional
    public Transaction transferMoneyToOwner(Transaction paymentTx) {
        Booking booking = paymentTx.getBooking();
        if (booking == null || booking.getItem() == null || booking.getItem().getOwner() == null) {
            return null;
        }

        User owner = booking.getItem().getOwner();
        BigDecimal platformFee = paymentTx.getAmount().multiply(PLATFORM_FEE_RATE);
        BigDecimal ownerEarnings = paymentTx.getAmount().subtract(platformFee);

        BigDecimal currentBalance = owner.getWalletBalance() != null ? owner.getWalletBalance() : BigDecimal.ZERO;
        owner.setWalletBalance(currentBalance.add(ownerEarnings));
        userRepository.save(owner);

        Transaction earning = new Transaction();
        earning.setUser(owner);
        earning.setAmount(ownerEarnings);
        earning.setFee(platformFee);
        earning.setType(TransactionType.PAYOUT);
        earning.setStatus(TransactionStatus.COMPLETED);
        earning.setDescription("Rental income: " + booking.getItem().getTitle());
        earning.setReferenceNumber("EARN-" + UUID.randomUUID());
        earning.setBooking(booking);
        earning.setCreatedAt(LocalDateTime.now(CAIRO_ZONE));
        return transactionRepository.save(earning);
    }

    public Page<TransactionDTO> getTransactionHistory(Long userId, Pageable pageable) {
        return transactionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toTransactionDTO);
    }

    private TransactionDTO toTransactionDTO(Transaction tx) {
        return TransactionDTO.builder()
                .id(tx.getId())
                .amount(tx.getAmount())
                .type(tx.getType())
                .status(tx.getStatus())
                .description(tx.getDescription())
                .referenceNumber(tx.getReferenceNumber())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
