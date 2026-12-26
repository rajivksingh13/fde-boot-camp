package com.pizza.assistant.ask;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.pizza.assistant.TestOrders;
import com.pizza.assistant.login.TestLogin;
import com.pizza.assistant.model.FakeModel;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AskControllerTest {

    private final AskService service = TestService.with(new FakeModel(0), new TestOrders());
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AskController(service, TestService.BRANDS, new Numbers()))
            .addFilters(TestLogin.filter()).build();

    @Test
    void answersAQuestion() throws Exception {
        mvc.perform(post("/v1/ask").header("Authorization", TestLogin.bearer("asha", "meera", "customer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Where is order 77?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.model").value("fake-light"))
                .andExpect(jsonPath("$.meta.toolCalls[0]").value("orderStatus(ORD-77)"));
    }

    @Test
    void refusesAnEmptyQuestion() throws Exception {
        mvc.perform(post("/v1/ask").header("Authorization", TestLogin.bearer("asha", "meera", "customer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"  \"}"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions askWith(String authorization) throws Exception {
        return mvc.perform(post("/v1/ask").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\": \"Where is my pizza?\"}"));
    }

    @Test
    void refusesACallWithoutAValidToken() throws Exception {
        String valid = TestLogin.bearer("asha", "meera", "customer");

        askWith(valid).andExpect(status().isOk());
        for (String wrong : List.of("", "asha", "Bearer ", "Bearer asha", valid.substring(0, valid.length() - 20))) {
            askWith(wrong).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void theOldHeaderOpensNoDoor() throws Exception {
        mvc.perform(post("/v1/ask").header("X-Customer", "asha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Where is my pizza?\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refusesABrandThatWeDontHave() throws Exception {
        askWith(TestLogin.bearer("stranger", "other", "customer")).andExpect(status().isForbidden());
    }
}
