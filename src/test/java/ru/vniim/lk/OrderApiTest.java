package ru.vniim.lk;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderApiTest extends ApiTestSupport {

    @Test
    void customerSeesOnlyOwnOrders() throws Exception {
        MockHttpSession first = registerCustomer("7801234564", "first@example.ru");
        JsonNode firstOrder = createOrder(first, "A-100");
        assertThat(firstOrder.path("number").asText()).startsWith("ЗЗ-");
        assertThat(firstOrder.path("status").asText()).isEqualTo("received");

        MockHttpSession second = registerCustomer("7812345675", "second@example.ru");
        createOrder(second, "B-200");

        mockMvc.perform(get("/api/orders").session(first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customer.inn").value("7801234564"))
                .andExpect(jsonPath("$[0].items[0].serials[0]").value("A-100"));

        long foreignId = firstOrder.path("id").asLong();
        mockMvc.perform(get("/api/orders/" + foreignId).session(second))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/orders/" + foreignId).session(first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(foreignId));
    }

    @Test
    void staffChangesStatusAndCustomerSeesIt() throws Exception {
        MockHttpSession customer = registerCustomer("7802345676", "status@example.ru");
        JsonNode order = createOrder(customer, "C-300");
        long id = order.path("id").asLong();

        MockHttpSession staff = loginStaff();
        mockMvc.perform(patch("/api/orders/" + id + "/status")
                        .session(staff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"in_progress\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("in_progress"))
                .andExpect(jsonPath("$.statusAt").isNotEmpty());

        mockMvc.perform(get("/api/orders/" + id).session(customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("in_progress"))
                .andExpect(jsonPath("$.statusAt").isNotEmpty());
    }

    @Test
    void customerCannotChangeStatus() throws Exception {
        MockHttpSession customer = registerCustomer("7813456787", "no-status@example.ru");
        long id = createOrder(customer, "D-400").path("id").asLong();

        mockMvc.perform(patch("/api/orders/" + id + "/status")
                        .session(customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"done\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void staffCannotCreateOrder() throws Exception {
        MockHttpSession staff = loginStaff();
        mockMvc.perform(post("/api/orders")
                        .session(staff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload("E-500")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void registrationRejectsInvalidInnChecksum() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bad-inn@example.ru",
                                  "password": "secret123",
                                  "inn": "7801234565",
                                  "phone": "+7 (999) 123-45-67",
                                  "personName": "Петров Пётр",
                                  "position": "Директор",
                                  "consent": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.field").value("inn"));
    }
}
