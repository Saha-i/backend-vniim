package ru.vniim.lk.config;

import java.time.Instant;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.repository.UserRepository;

@Component
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminLogin;
    private final String adminPassword;

    public DataSeeder(UserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.admin.login:operator}") String adminLogin,
                      @Value("${app.admin.password}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminLogin = adminLogin;
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Задайте пароль сотрудника переменной окружения APP_ADMIN_PASSWORD");
        }
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Optional<User> existing = userRepository.findByUsernameIgnoreCase(adminLogin);
        if (existing.isPresent()) {
            User staff = existing.get();
            // Позволяет задать пароль сотрудника через APP_ADMIN_PASSWORD при каждом деплое.
            if (!passwordEncoder.matches(adminPassword, staff.getPasswordHash())) {
                staff.setPasswordHash(passwordEncoder.encode(adminPassword));
                userRepository.save(staff);
            }
            return;
        }

        User staff = new User();
        staff.setUsername(adminLogin);
        staff.setEmail("operator@vniim.ru");
        staff.setPasswordHash(passwordEncoder.encode(adminPassword));
        staff.setRole(Role.STAFF);
        staff.setName("Иванов Иван Иванович");
        staff.setPersonName("Иванов Иван Иванович");
        staff.setPosition("Оператор приёмной");
        staff.setCreatedAt(Instant.now());
        userRepository.save(staff);
    }
}
