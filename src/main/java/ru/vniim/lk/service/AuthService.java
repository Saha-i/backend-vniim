package ru.vniim.lk.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.vniim.lk.dto.LoginRequest;
import ru.vniim.lk.dto.RegisterRequest;
import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.exception.ApiException;
import ru.vniim.lk.repository.UserRepository;
import ru.vniim.lk.security.UserPrincipal;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final DemoCompanyService companyService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       DemoCompanyService companyService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.companyService = companyService;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String inn = ValidationUtils.digits(request.inn());

        if (!ValidationUtils.isValidInn(inn)) {
            throw ApiException.badRequest("ИНН не проходит проверку контрольного числа. Проверьте номер.", "inn");
        }
        DemoCompanyService.Company company = companyService.byInn(inn)
                .orElseThrow(() -> ApiException.badRequest(
                        "В демонстрационной базе нет организации с таким ИНН.", "inn"));

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Аккаунт с такой почтой уже зарегистрирован.");
        }
        if (userRepository.existsByInn(inn)) {
            throw ApiException.conflict("Организация с таким ИНН уже зарегистрирована. Войдите в существующий аккаунт.");
        }

        String phone = ValidationUtils.normalizePhone(request.phone());
        if (phone == null) {
            throw ApiException.badRequest("Укажите телефон: +7 (999) 123-45-67.", "phone");
        }

        LocalDate mchdDate = validateMchd(request);

        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setInn(inn);
        user.setName(company.name());
        user.setFullName(company.fullName());
        user.setKpp(company.kpp());
        user.setOgrn(company.ogrn());
        user.setKind(company.kind());
        user.setAddress(company.address());
        user.setPhone(phone);
        user.setPersonName(request.personName().trim());
        user.setPosition(request.position().trim());
        user.setMchdNumber(blankToNull(request.mchdNumber()));
        user.setMchdDate(mchdDate);
        user.setMchdCenter(blankToNull(request.mchdCenter()));
        user.setCreatedAt(Instant.now());
        return userRepository.save(user);
    }

    private LocalDate validateMchd(RegisterRequest request) {
        String number = blankToNull(request.mchdNumber());
        String dateRaw = blankToNull(request.mchdDate());
        String center = blankToNull(request.mchdCenter());
        if (number == null && dateRaw == null && center == null) {
            return null;
        }
        if (number == null) {
            throw ApiException.badRequest("Укажите номер МЧД.", "mchdNumber");
        }
        if (dateRaw == null) {
            throw ApiException.badRequest("Укажите дату выдачи МЧД.", "mchdDate");
        }
        LocalDate date = ValidationUtils.parseDate(dateRaw, "mchdDate", "Укажите дату в формате ГГГГ-ММ-ДД.");
        if (date.isAfter(LocalDate.now()) || date.isBefore(LocalDate.of(2000, 1, 1))) {
            throw ApiException.badRequest("Дата выдачи МЧД не может быть позже сегодняшней.", "mchdDate");
        }
        if (center == null) {
            throw ApiException.badRequest("Укажите удостоверяющий центр.", "mchdCenter");
        }
        return date;
    }

    public User login(LoginRequest request) {
        String login = request.login().trim();
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(login, request.password()));
            return currentUser(authentication);
        } catch (BadCredentialsException ex) {
            throw ApiException.unauthorized("Неверная почта или пароль.");
        }
    }

    @Transactional(readOnly = true)
    public User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return currentUser(authentication);
    }

    @Transactional(readOnly = true)
    public User currentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw ApiException.unauthorized("Требуется вход в кабинет.");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.unauthorized("Сессия устарела. Войдите снова."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
