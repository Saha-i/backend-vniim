package ru.vniim.lk;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SupportApiTest extends ApiTestSupport {

    @Test
    void customerCreatesTicketAndStaffClosesIt() throws Exception {
        MockHttpSession customer = registerCustomer("7804567890", "support@example.ru");

        String response = mockMvc.perform(multipart("/api/support")
                        .param("subject", "Не подтягивается тип СИ")
                        .param("message", "В заявке не заполнился тип прибора по номеру реестра.")
                        .session(customer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("new"))
                .andExpect(jsonPath("$.customer.inn").value("7804567890"))
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        JsonNode ticket = objectMapper.readTree(response);
        long id = ticket.path("id").asLong();
        assertThat(ticket.path("number").asText()).startsWith("ОБ-");

        MockHttpSession staff = loginStaff();
        mockMvc.perform(get("/api/support/" + id).session(staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Не подтягивается тип СИ"));

        mockMvc.perform(patch("/api/support/" + id + "/status")
                        .session(staff)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"closed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("closed"))
                .andExpect(jsonPath("$.statusAt").isNotEmpty());

        mockMvc.perform(get("/api/support/" + id).session(customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("closed"));
    }

    @Test
    void customerCannotCloseOwnTicket() throws Exception {
        MockHttpSession customer = registerCustomer("780234567839", "no-close@example.ru");

        String response = mockMvc.perform(multipart("/api/support")
                        .param("subject", "Вопрос по счёту")
                        .param("message", "Подскажите, когда будет выставлен счёт по заявке.")
                        .session(customer))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = objectMapper.readTree(response).path("id").asLong();

        mockMvc.perform(patch("/api/support/" + id + "/status")
                        .session(customer)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"closed\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotCreateTicket() throws Exception {
        MockHttpSession staff = loginStaff();
        mockMvc.perform(multipart("/api/support")
                        .param("subject", "Служебное обращение")
                        .param("message", "Сотрудник не должен создавать обращения заказчика.")
                        .session(staff))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotReadForeignTicket() throws Exception {
        MockHttpSession owner = createCustomerDirect("9900000002", "owner@example.ru");
        String response = mockMvc.perform(multipart("/api/support")
                        .param("subject", "Чужое обращение")
                        .param("message", "Это обращение не должно быть видно другому заказчику.")
                        .session(owner))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        long id = objectMapper.readTree(response).path("id").asLong();

        MockHttpSession stranger = createCustomerDirect("9900000001", "stranger@example.ru");
        mockMvc.perform(get("/api/support/" + id).session(stranger))
                .andExpect(status().isForbidden());
    }
}
