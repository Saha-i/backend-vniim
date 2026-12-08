package ru.vniim.lk;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextBeforeModesTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.web.ServletTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.repository.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// В JDK 25 на этой машине Mockito не может подключить agent из-за кириллицы в пути к .m2.
// Нам Mockito не нужен: тесты поднимают настоящий контекст и ходят через MockMvc.
@TestExecutionListeners(
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS,
        listeners = {
                ServletTestExecutionListener.class,
                DependencyInjectionTestExecutionListener.class,
                DirtiesContextBeforeModesTestExecutionListener.class,
                DirtiesContextTestExecutionListener.class
        })
abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected MockHttpSession registerCustomer(String inn, String email) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", email,
                "password", "secret123",
                "inn", inn,
                "phone", "+7 (999) 123-45-67",
                "personName", "Петров Пётр Петрович",
                "position", "Директор",
                "consent", true
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    /**
     * Создаёт заказчика напрямую, минуя ограничение «только демо-ИНН».
     * Нужен для проверок доступа, где важен не сценарий регистрации, а второй аккаунт.
     */
    protected MockHttpSession createCustomerDirect(String inn, String email) throws Exception {
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        user.setRole(Role.CUSTOMER);
        user.setInn(inn);
        user.setName("Тестовая организация");
        user.setFullName("Общество с ограниченной ответственностью «Тестовая организация»");
        user.setKind("legal");
        user.setPhone("+79991234567");
        user.setPersonName("Петров Пётр Петрович");
        user.setPosition("Директор");
        user.setCreatedAt(Instant.now());
        userRepository.save(user);
        return login(email, "secret123");
    }

    protected MockHttpSession login(String login, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "login", login,
                "password", password
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected MockHttpSession loginStaff() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "login", "operator",
                "password", "adminIvanov"
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected JsonNode createOrder(MockHttpSession session, String serial) throws Exception {
        String body = orderPayload(serial);
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    protected String orderPayload(String serial) {
        return """
                {
                  "workType": "poverka",
                  "requestType": "once",
                  "contactName": "Пётр Петров",
                  "contactEmail": "petrov@example.ru",
                  "contactPhone": "+7 (999) 123-45-67",
                  "comment": "Проверка перед отгрузкой",
                  "items": [
                    {
                      "name": "Манометр",
                      "type": "760B",
                      "serials": ["%s"],
                      "service": "poverka",
                      "regNumber": "30053-05",
                      "areaId": "pressure"
                    }
                  ]
                }
                """.formatted(serial);
    }
}
