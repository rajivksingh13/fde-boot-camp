package com.pizza.order;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Runs without a database and without starting the whole application. */
class OrderControllerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new OrderController(orders)).build();

    private final Order late = new Order("ORD-77", "1 Farmhouse", "ON_THE_WAY", 60, new BigDecimal("300.00"));

    @Test
    void customerSeesOwnOrder() throws Exception {
        when(orders.find("ORD-77", "asha")).thenReturn(Optional.of(late));

        mvc.perform(get("/v1/orders/ORD-77").header("X-Customer", "asha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_THE_WAY"))
                .andExpect(jsonPath("$.minutesLate").value(60));
    }

    @Test
    void customerCannotSeeSomeoneElsesOrder() throws Exception {
        when(orders.find("ORD-91", "asha")).thenReturn(Optional.empty());

        mvc.perform(get("/v1/orders/ORD-91").header("X-Customer", "asha"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsOwnOrders() throws Exception {
        when(orders.findAll("asha")).thenReturn(List.of(late));

        mvc.perform(get("/v1/orders").header("X-Customer", "asha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("ORD-77"));
    }

    @Test
    void refusesACallWithoutACustomer() throws Exception {
        mvc.perform(get("/v1/orders/ORD-77")).andExpect(status().isBadRequest());
    }
}
