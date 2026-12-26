package com.pizza.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.pizza.order.login.Person;
import org.junit.jupiter.api.Test;

/** Money rules: the most important tests of this service. */
class RefundServiceTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final RefundRepository refunds = mock(RefundRepository.class);
    private final RefundService service = new RefundService(orders, refunds);
    private final Person ravi = new Person("ravi", "meera", "manager");
    private final Person meena = new Person("meena", "nightowl", "manager");

    private void order(int minutesLate, String total) {
        when(orders.find("ORD-1", "asha")).thenReturn(
                Optional.of(new Order("ORD-1", "1 Farmhouse", "DELIVERED", minutesLate, new BigDecimal(total))));
    }

    @Test
    void halfThePriceForALateOrder() {
        order(45, "300.00");
        Refund created = new Refund(1L, "ORD-1", new BigDecimal("150.00"), "PENDING");
        when(refunds.findByOrder("ORD-1")).thenReturn(Optional.empty(), Optional.of(created));

        assertEquals("PENDING", service.request("ORD-1", "asha").orElseThrow().status());
        verify(refunds).create("ORD-1", new BigDecimal("150.00"));
    }

    @Test
    void nothingIfTheOrderIsNotLateEnough() {
        order(44, "300.00");
        when(refunds.findByOrder("ORD-1")).thenReturn(Optional.empty());

        assertEquals("NOT_LATE_ENOUGH", service.request("ORD-1", "asha").orElseThrow().status());
        verify(refunds, never()).create(any(), any());
    }

    @Test
    void aPersonHandlesLargeAmounts() {
        order(60, "1000.02");
        when(refunds.findByOrder("ORD-1")).thenReturn(Optional.empty());

        assertEquals("NEEDS_A_PERSON", service.request("ORD-1", "asha").orElseThrow().status());
        verify(refunds, never()).create(any(), any());
    }

    @Test
    void askingTwiceNeverCreatesASecondRefund() {
        order(60, "300.00");
        when(refunds.findByOrder("ORD-1")).thenReturn(
                Optional.of(new Refund(1L, "ORD-1", new BigDecimal("150.00"), "APPROVED")));

        assertEquals("APPROVED", service.request("ORD-1", "asha").orElseThrow().status());
        verify(refunds, never()).create(any(), any());
    }

    @Test
    void aManagerSeesAndDecidesOnlyTheOwnBrand() {
        Refund waiting = new Refund(1L, "ORD-1", new BigDecimal("150.00"), "PENDING");
        when(refunds.findPending("meera")).thenReturn(List.of(waiting));
        when(refunds.decide(1, "APPROVED", "ravi", "meera")).thenReturn(true);

        assertEquals(List.of(waiting), service.pending(ravi));
        assertTrue(service.pending(meena).isEmpty());
        assertTrue(service.decide(1, true, ravi));
        assertFalse(service.decide(1, true, meena));
    }

    @Test
    void aCustomerCanNeitherSeeNorDecide() {
        Person asha = new Person("asha", "meera", "customer");

        assertThrows(Person.NotAllowed.class, () -> service.pending(asha));
        assertThrows(Person.NotAllowed.class, () -> service.decide(1, true, asha));
        verify(refunds, never()).decide(anyLong(), any(), any(), any());
    }

    @Test
    void noRefundForSomeoneElsesOrder() {
        when(orders.find("ORD-1", "kiran")).thenReturn(Optional.empty());

        assertTrue(service.request("ORD-1", "kiran").isEmpty());
        verify(refunds, never()).create(any(), any());
    }
}
