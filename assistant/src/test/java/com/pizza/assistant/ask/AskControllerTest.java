package com.pizza.assistant.ask;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pizza.assistant.TestOrders;
import com.pizza.assistant.model.FakeModel;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AskControllerTest {

    private final AskService service = TestService.with(new FakeModel(0), new TestOrders());
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AskController(service, TestService.BRANDS, new Numbers())).build();

    @Test
    void answersAQuestion() throws Exception {
        mvc.perform(post("/v1/ask").header("X-Customer", "asha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Where is order 77?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.model").value("fake-light"))
                .andExpect(jsonPath("$.meta.toolCalls[0]").value("orderStatus(ORD-77)"));
    }

    @Test
    void refusesAnEmptyQuestion() throws Exception {
        mvc.perform(post("/v1/ask").header("X-Customer", "asha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refusesACallWithoutACustomer() throws Exception {
        mvc.perform(post("/v1/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Where is my pizza?\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refusesACustomerWithoutABrand() throws Exception {
        mvc.perform(post("/v1/ask").header("X-Customer", "stranger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Where is my pizza?\"}"))
                .andExpect(status().isForbidden());
    }
}
