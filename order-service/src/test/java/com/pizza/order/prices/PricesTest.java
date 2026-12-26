package com.pizza.order.prices;

import static com.pizza.order.login.TestTokens.bearer;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.pizza.order.login.TestTokens;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

/** Who may change a price, and what happens to the event. Without a database and without Kafka. */
class PricesTest {

    private final PriceRepository prices = mock(PriceRepository.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new PriceController(new PriceService(prices)))
            .addFilters(TestTokens.filter()).build();

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final PriceSender sender = new PriceSender(prices, kafka, JsonMapper.builder().build());

    private final PriceChange farmhouse = new PriceChange("meera", "Farmhouse pizza", 310, 1);
    private final PriceChange margherita = new PriceChange("meera", "Margherita pizza", 210, 4);

    private int change(String person, String brand, String role, String item, String price) throws Exception {
        return mvc.perform(put("/v1/staff/prices").header("Authorization", bearer(person, brand, role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"item\":\"" + item + "\",\"priceInr\":" + price + "}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void aManagerChangesAPriceOfTheOwnBrand() throws Exception {
        when(prices.change(eq("nightowl"), eq("Farmhouse pizza"), eq(270), eq("meena"), any())).thenReturn(true);

        assertEquals(204, change("meena", "nightowl", "manager", "Farmhouse pizza", "270"));
        // the brand is the one in the token: the other brand is never touched
        verify(prices, never()).change(eq("meera"), any(), anyInt(), any(), any());
    }

    @Test
    void aCustomerCannotChangeOrSeeThem() throws Exception {
        assertEquals(403, change("asha", "meera", "customer", "Farmhouse pizza", "1"));
        mvc.perform(get("/v1/staff/prices").header("Authorization", bearer("asha", "meera", "customer")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/v1/staff/prices")).andExpect(status().isUnauthorized());
        verify(prices, never()).change(any(), any(), anyInt(), any(), any());
    }

    @Test
    void refusesATypingMistake() throws Exception {
        for (String price : List.of("0", "-300", "5001")) {
            assertEquals(400, change("ravi", "meera", "manager", "Farmhouse pizza", price), price);
        }
        verify(prices, never()).change(any(), any(), anyInt(), any(), any());
    }

    @Test
    void anUnknownItemIsNotFound() throws Exception {
        assertEquals(404, change("ravi", "meera", "manager", "Sushi", "300"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsWhatTheContractSays() {
        when(prices.findWaiting()).thenReturn(List.of(new PriceRepository.Waiting(farmhouse, "demo-7")));
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));

        sender.sendWaiting();

        ArgumentCaptor<ProducerRecord<String, String>> sent = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafka).send(sent.capture());
        assertEquals("prices", sent.getValue().topic());
        assertEquals("meera/Farmhouse pizza", sent.getValue().key());
        assertEquals(JsonMapper.builder().build().readTree("""
                        {"brand": "meera", "item": "Farmhouse pizza", "priceInr": 310, "version": 1}"""),
                JsonMapper.builder().build().readTree(sent.getValue().value()));
        assertArrayEquals("demo-7".getBytes(), sent.getValue().headers().lastHeader("X-Request-Id").value());
        verify(prices).markSent(farmhouse);
    }

    @Test
    void nothingIsLostWhileKafkaIsDown() {
        when(prices.findWaiting()).thenReturn(List.of(
                new PriceRepository.Waiting(farmhouse, null), new PriceRepository.Waiting(margherita, null)));
        when(kafka.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")))
                .thenReturn(CompletableFuture.completedFuture(null));

        sender.sendWaiting();
        verify(prices, never()).markSent(any()); // both still wait
        verify(kafka, times(1)).send(any(ProducerRecord.class));

        sender.sendWaiting(); // Kafka is back
        verify(prices).markSent(farmhouse);
        verify(prices).markSent(margherita);
    }
}
