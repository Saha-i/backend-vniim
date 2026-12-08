package ru.vniim.lk.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import ru.vniim.lk.dto.LegacyImportRequest;
import ru.vniim.lk.dto.LegacyImportResult;
import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.exception.ApiException;
import ru.vniim.lk.repository.UserRepository;

/**
 * Однократный перенос данных из localStorage старого кабинета.
 * Пароли перенести нельзя (в браузере был PBKDF2, здесь BCrypt),
 * поэтому заказчики сначала регистрируются заново, а заявки/обращения
 * привязываются к их email.
 */
@Service
public class LegacyImportService {

    private final UserRepository userRepository;
    private final OrderService orderService;
    private final SupportService supportService;

    public LegacyImportService(UserRepository userRepository,
                               OrderService orderService,
                               SupportService supportService) {
        this.userRepository = userRepository;
        this.orderService = orderService;
        this.supportService = supportService;
    }

    public LegacyImportResult importData(LegacyImportRequest request) {
        int importedOrders = 0;
        int skippedOrders = 0;
        int importedTickets = 0;
        int skippedTickets = 0;
        List<String> messages = new ArrayList<>();

        if (request.orders() != null) {
            int index = 0;
            for (LegacyImportRequest.LegacyOrder legacy : request.orders()) {
                index++;
                User customer = findCustomer(legacy.customerEmail());
                if (customer == null) {
                    skippedOrders++;
                    messages.add("Заявка №" + index + ": заказчик " + legacy.customerEmail()
                            + " не найден — сначала зарегистрируйте его.");
                    continue;
                }
                try {
                    orderService.importOrder(customer, legacy);
                    importedOrders++;
                } catch (ApiException | IllegalArgumentException ex) {
                    skippedOrders++;
                    messages.add("Заявка №" + index + ": " + ex.getMessage());
                } catch (RuntimeException ex) {
                    skippedOrders++;
                    messages.add("Заявка №" + index + ": ошибка сохранения (" + ex.getClass().getSimpleName() + ").");
                }
            }
        }

        if (request.support() != null) {
            int index = 0;
            for (LegacyImportRequest.LegacyTicket legacy : request.support()) {
                index++;
                User customer = findCustomer(legacy.customerEmail());
                if (customer == null) {
                    skippedTickets++;
                    messages.add("Обращение №" + index + ": заказчик " + legacy.customerEmail()
                            + " не найден — сначала зарегистрируйте его.");
                    continue;
                }
                String subject = legacy.subject() == null ? "" : legacy.subject().trim();
                String message = legacy.message() == null ? "" : legacy.message().trim();
                if (subject.length() < 3 || subject.length() > 120 || message.length() < 10 || message.length() > 2000) {
                    skippedTickets++;
                    messages.add("Обращение №" + index + ": тема 3–120 и текст 10–2000 символов.");
                    continue;
                }
                try {
                    supportService.importTicket(customer, legacy);
                    importedTickets++;
                } catch (ApiException | IllegalArgumentException ex) {
                    skippedTickets++;
                    messages.add("Обращение №" + index + ": " + ex.getMessage());
                } catch (RuntimeException ex) {
                    skippedTickets++;
                    messages.add("Обращение №" + index + ": ошибка сохранения (" + ex.getClass().getSimpleName() + ").");
                }
            }
        }

        return new LegacyImportResult(importedOrders, skippedOrders, importedTickets, skippedTickets, messages);
    }

    private User findCustomer(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .filter(user -> user.getRole() == Role.CUSTOMER)
                .orElse(null);
    }
}
