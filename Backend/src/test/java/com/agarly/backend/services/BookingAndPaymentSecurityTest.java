package com.agarly.backend.services;

import com.agarly.backend.dtos.UpdateBookingRequest;
import com.agarly.backend.models.Booking;
import com.agarly.backend.models.Enums.BookingStatus;
import com.agarly.backend.models.Enums.PriceUnit;
import com.agarly.backend.models.Enums.TransactionStatus;
import com.agarly.backend.models.Enums.TransactionType;
import com.agarly.backend.models.Item;
import com.agarly.backend.models.Transaction;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.BookingRepository;
import com.agarly.backend.repos.ItemRepository;
import com.agarly.backend.repos.TransactionRepository;
import com.agarly.backend.repos.UserRepository;
import com.agarly.backend.services.payment.InternalWalletPaymentStrategy;
import com.agarly.backend.services.payment.PaymentContext;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingAndPaymentSecurityTest {

    @Test
    void walletStrategyRejectsNonPositiveAmountAndAtomicInsufficientBalance() {
        UserRepository userRepo = mock(UserRepository.class);
        InternalWalletPaymentStrategy strategy = new InternalWalletPaymentStrategy();
        ReflectionTestUtils.setField(strategy, "userRepository", userRepo);

        User user = new User();
        user.setId(1L);

        assertFalse(strategy.initiatePayment(PaymentContext.builder().user(user).amount(-100.0).build()).isSuccess());
        assertFalse(strategy.initiatePayment(PaymentContext.builder().user(user).amount(0.0).build()).isSuccess());
        verifyNoInteractions(userRepo);

        when(userRepo.deductWalletBalance(1L, BigDecimal.valueOf(50.0))).thenReturn(0);
        assertFalse(strategy.initiatePayment(PaymentContext.builder().user(user).amount(50.0).build()).isSuccess());
    }

    @Test
    void bookingUpdateStatusEnforcesOwnershipTransitionsAndSingleRefund() {
        BookingRepository bookingRepo = mock(BookingRepository.class);
        TransactionRepository txRepo = mock(TransactionRepository.class);
        ItemRepository itemRepo = mock(ItemRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        EventService eventService = mock(EventService.class);
        PaymentService paymentService = mock(PaymentService.class);

        BookingService service = new BookingService();
        ReflectionTestUtils.setField(service, "bookingRepository", bookingRepo);
        ReflectionTestUtils.setField(service, "transactionRepository", txRepo);
        ReflectionTestUtils.setField(service, "itemRepository", itemRepo);
        ReflectionTestUtils.setField(service, "userRepository", userRepo);
        ReflectionTestUtils.setField(service, "eventService", eventService);
        ReflectionTestUtils.setField(service, "paymentService", paymentService);

        User owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");
        User borrower = new User();
        borrower.setId(2L);
        borrower.setUsername("borrower");
        Item item = new Item();
        item.setId(10L);
        item.setTitle("Drill");
        item.setOwner(owner);
        Booking booking = new Booking();
        booking.setId(100L);
        booking.setItem(item);
        booking.setBorrower(borrower);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepo.findById(100L)).thenReturn(Optional.of(booking));
        when(bookingRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateBookingRequest approve = new UpdateBookingRequest();
        approve.setStatus(BookingStatus.APPROVED);
        assertThrows(AccessDeniedException.class, () -> service.updateStatus(999L, 100L, approve));

        booking.setStatus(BookingStatus.REJECTED);
        assertThrows(IllegalArgumentException.class, () -> service.updateStatus(1L, 100L, approve));

        booking.setStatus(BookingStatus.PENDING);
        Transaction paymentTx = new Transaction();
        paymentTx.setAmount(BigDecimal.valueOf(200));
        when(txRepo.findFirstByBookingIdAndTypeAndStatus(100L, TransactionType.PAYMENT, TransactionStatus.COMPLETED))
                .thenReturn(Optional.of(paymentTx));
        when(txRepo.existsByBookingIdAndType(100L, TransactionType.REFUND)).thenReturn(true);

        UpdateBookingRequest reject = new UpdateBookingRequest();
        reject.setStatus(BookingStatus.REJECTED);
        service.updateStatus(1L, 100L, reject);
        verify(userRepo, never()).save(any());
    }

    @Test
    void itemLendAndReturnRejectNonOwner() {
        ItemRepository itemRepo = mock(ItemRepository.class);
        ItemService service = new ItemService();
        ReflectionTestUtils.setField(service, "itemRepository", itemRepo);

        User owner = new User();
        owner.setId(1L);
        User stranger = new User();
        stranger.setId(9L);
        Item item = new Item();
        item.setId(5L);
        item.setOwner(owner);

        when(itemRepo.findById(5L)).thenReturn(Optional.of(item));

        assertThrows(AccessDeniedException.class, () -> service.lendItem(5L, stranger, null, stranger));
        assertThrows(AccessDeniedException.class, () -> service.returnItem(5L, stranger));
    }

    @Test
    void calculateBookingTotalIncludesFivePercentFeeAndIgnoresClientPrice() {
        PaymentService service = new PaymentService(null, null, null, null, List.of(), null, null);
        Item item = new Item();
        item.setPricePerDay(BigDecimal.valueOf(220));
        item.setPriceUnit(PriceUnit.DAY);

        Booking booking = new Booking();
        booking.setItem(item);
        booking.setStartDate(LocalDate.of(2026, 12, 28));
        booking.setEndDate(LocalDate.of(2026, 12, 30));

        assertEquals(new BigDecimal("693.00"), service.calculateBookingTotal(booking));
    }
}
