package ru.vniim.lk.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

/**
 * Демонстрационный справочник организаций вместо ЕГРЮЛ.
 * ИНН/ОГРН совпадают с data.js фронтенда, чтобы регистрация работала одинаково.
 */
@Service
public class DemoCompanyService {

    public record Company(
            String inn,
            String kind,
            String name,
            String fullName,
            String kpp,
            String ogrn,
            String address,
            String director,
            String activity
    ) {
    }

    private final Map<String, Company> companies = new LinkedHashMap<>();

    public DemoCompanyService() {
        add(new Company("7801234564", "legal", "ООО «Северная метрология»",
                "Общество с ограниченной ответственностью «Северная метрология»",
                "780101001", "1157847123456",
                "190005, Санкт-Петербург, Московский пр., 19, лит. А",
                "Иванов Сергей Петрович", "Производство приборов контроля и измерений"));
        add(new Company("7812345675", "legal", "АО «Прибор-Сервис»",
                "Акционерное общество «Прибор-Сервис»",
                "781201001", "1027801234567",
                "197342, Санкт-Петербург, ул. Белоостровская, 17, корп. 2",
                "Морозова Елена Викторовна", "Ремонт и обслуживание измерительной техники"));
        add(new Company("7802345676", "legal", "ООО «ТеплоУчёт СПб»",
                "Общество с ограниченной ответственностью «ТеплоУчёт СПб»",
                "780201001", "1177847234567",
                "196084, Санкт-Петербург, ул. Заозёрная, 8, лит. Б",
                "Ковалёв Дмитрий Андреевич", "Установка и обслуживание узлов учёта тепла"));
        add(new Company("7813456787", "legal", "ПАО «ЭнергоНаладка»",
                "Публичное акционерное общество «ЭнергоНаладка»",
                "781301001", "1027802345678",
                "191119, Санкт-Петербург, ул. Правды, 10",
                "Белов Артём Николаевич", "Пусконаладка энергетического оборудования"));
        add(new Company("7804567890", "legal", "ООО «МедТехника Северо-Запад»",
                "Общество с ограниченной ответственностью «МедТехника Северо-Запад»",
                "780401001", "1167847345678",
                "194044, Санкт-Петербург, Выборгская наб., 45",
                "Соколова Ирина Павловна", "Поставка и сервис медицинского оборудования"));
        add(new Company("780234567839", "entrepreneur", "ИП Смирнов Алексей Петрович",
                "Индивидуальный предприниматель Смирнов Алексей Петрович",
                "", "31578471234567",
                "190013, Санкт-Петербург, ул. Рузовская, 12, кв. 5",
                "Смирнов Алексей Петрович", "Монтаж и поверка приборов учёта"));
    }

    private void add(Company company) {
        companies.put(company.inn(), company);
    }

    public Optional<Company> byInn(String inn) {
        return Optional.ofNullable(companies.get(inn));
    }

    public List<Company> demoCompanies(int limit) {
        return companies.values().stream().limit(limit).toList();
    }
}
