# Личный кабинет ФГУП «ВНИИМ им. Д.И. Менделеева»

Единый бэкенд на **Java 17 + Spring Boot 3.5** для двух кабинетов:

- кабинет заказчика — `http://localhost:8080/customer/`;
- кабинет сотрудника — `http://localhost:8080/staff/`.

Node.js-серверы и localStorage больше не нужны: заявки, обращения, пользователи,
статусы и вложения живут на сервере. Оба кабинета работают с одним REST API и одной БД,
поэтому заявка, созданная заказчиком, сразу видна сотруднику, а смена статуса —
заказчику.

## Что внутри

```
vniim-bac/
├── pom.xml
├── README.md
├── tools/
│   ├── export-localstorage.js      # экспорт старых данных из браузера
│   └── import-legacy.mjs           # импорт экспорта в новый бэкенд
├── src/main/java/ru/vniim/lk/
│   ├── LkApplication.java
│   ├── config/                     # Security, CORS, RestClient, seed, логирование
│   ├── controller/                 # Auth, Order, Support, Profile, Arshin, AdminImport
│   ├── dto/                        # запросы/ответы + Bean Validation
│   ├── entity/                     # User, Order, OrderItem, SupportTicket, вложения
│   ├── exception/                  # ApiException + @RestControllerAdvice
│   ├── repository/                 # Spring Data JPA
│   ├── security/                   # UserDetails, 401/403 JSON
│   └── service/                    # бизнес-логика, цены, Аршин, файлы, импорт
├── src/main/resources/
│   ├── application.yml
│   ├── application-postgres.yml
│   ├── db/migration/V1__init.sql   # схема Flyway
│   └── static/
│       ├── customer/               # HTML/CSS/JS кабинета заказчика
│       └── staff/                  # HTML/CSS/JS кабинета сотрудника
└── src/test/java/ru/vniim/lk/
    ├── ApiTestSupport.java
    ├── OrderApiTest.java
    └── SupportApiTest.java
```

Базовые HTML, CSS и Bootstrap обоих кабинетов сохранены. Слой данных
`assets/store.js` переведён на `fetch`; в страничных скриптах добавлены `async/await`
в местах вызова API. В кабинете заказчика точечно доработан интерфейс: способ передачи
СИ выбран на уровне всей заявки, статусы подсвечены, список заявок обновляется без
перезагрузки страницы.

## Требования

- JDK 17 (проект также собирается на JDK 21/25, но целевая версия — 17).
- Maven 3.9+.
- Интернет — только для загрузки зависимостей Maven и запросов к ФГИС «Аршин».

Docker, PostgreSQL, Kafka, RabbitMQ и React не нужны.

### Установка JDK 17 и Maven

Windows (PowerShell, winget):

```powershell
winget install --id EclipseAdoptium.Temurin.17.JDK -e
winget install --id Apache.Maven -e
```

Если winget недоступен — Chocolatey:

```powershell
choco install temurin17 maven -y
```

macOS:

```bash
brew install --cask temurin@17
brew install maven
```

Debian/Ubuntu:

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven
```

Проверка:

```bash
java -version    # должно быть 17.x
mvn -version     # Java version: 17.x
```

Если `JAVA_HOME` не задан, укажите его на каталог JDK 17. В Windows:
«Система → Переменные среды → JAVA_HOME».

## Запуск

Из корня проекта:

```bash
mvn spring-boot:run
```

Или соберите jar и запустите его:

```bash
mvn clean package
java -jar target/lk-1.0.0.jar
```

Приложение поднимется на `http://localhost:8080`.

- Кабинет заказчика: <http://localhost:8080/customer/>
- Кабинет сотрудника: <http://localhost:8080/staff/>
- Корень `/` перенаправляет в кабинет заказчика.

### Доступ сотрудника

Учётная запись создаётся автоматически при первом запуске (`DataSeeder`) и хранится
в БД как BCrypt-хэш. Логин по умолчанию — `operator` (меняется через `APP_ADMIN_LOGIN`),
пароль задаётся **только** переменной окружения `APP_ADMIN_PASSWORD`:

```bash
set APP_ADMIN_PASSWORD=ваш_пароль
```

Без `APP_ADMIN_PASSWORD` приложение не стартует — так пароль не попадает в репозиторий.
Если пользователь уже существует, `DataSeeder` при каждом запуске приводит его пароль
к значению из `APP_ADMIN_PASSWORD`.

### Регистрация заказчика

Регистрация доступна для организаций из демо-справочника (как в старом кабинете):

| ИНН | Организация |
|---|---|
| 7801234564 | ООО «Северная метрология» |
| 7812345675 | АО «Прибор-Сервис» |
| 7802345676 | ООО «ТеплоУчёт СПб» |
| 7813456787 | ПАО «ЭнергоНаладка» |
| 7804567890 | ООО «МедТехника Северо-Запад» |
| 780234567839 | ИП Смирнов Алексей Петрович |

Пароль — от 8 до 72 символов. Телефон — российский, 11 цифр.

## Как это работает

### Авторизация

- Пароли — `BCryptPasswordEncoder`.
- Вход — `POST /api/auth/login`, серверная сессия `HttpSession`
  (cookie `VNIIM_SESSION`, HttpOnly, SameSite=Lax, 12 часов).
- Роли: `CUSTOMER` и `STAFF`; проверяются через Spring Security и `@PreAuthorize`.
- 401 и 403 возвращаются JSON-ом `{code, message}`.
- JS отправляет запросы с `credentials: 'include'`.

### Статусы

- Заявка: `received` → `in_progress` → `done`.
- Обращение: `new` → `closed`.
- Старые значения `new`/`cancelled` из localStorage при импорте преобразуются.
- В кабинете заказчика статусы подсвечены: «В работе» — жёлтый, «Выполнена» — зелёный.
  Список заявок обновляется каждые 5 секунд и при возврате на вкладку, без перезагрузки.
- Способ передачи СИ выбирается один раз на всю заявку; реквизиты доставки
  (компания, даты, ЭДО) по-прежнему заполняются по каждой позиции.

### Где лежат файлы

- БД: `./data/vniim.mv.db` (H2, файловый режим).
- Вложения и доверенности: `./data/uploads/`.
- Метаданные файлов — в БД, сами файлы — на диске. Это позволяет не зависеть
  от диалекта BLOB в H2/PostgreSQL.

### Цены

Демонстрационный прайс — 10 000 ₽ за одно СИ (как в `data.js`). Цена считается
на сервере, клиентское значение не принимается. Замените `PriceService` на реальный
прайс института.

## REST API

| Метод | Путь | Роль | Назначение |
|---|---|---|---|
| POST | `/api/auth/register` | — | регистрация заказчика |
| POST | `/api/auth/login` | — | вход |
| POST | `/api/auth/logout` | любая | выход |
| GET | `/api/auth/me` | любая | текущий пользователь |
| GET | `/api/orders` | CUSTOMER/STAFF | список: заказчик — только свои, сотрудник — все |
| GET | `/api/orders/{id}` | CUSTOMER/STAFF | заявка (чужая — 403) |
| POST | `/api/orders` | CUSTOMER | создать заявку |
| PATCH | `/api/orders/{id}/status` | STAFF | сменить статус |
| GET | `/api/support` | CUSTOMER/STAFF | обращения |
| GET | `/api/support/{id}` | CUSTOMER/STAFF | обращение |
| POST | `/api/support` | CUSTOMER | создать обращение (multipart, до 5 файлов) |
| PATCH | `/api/support/{id}/status` | STAFF | закрыть/вернуть в работу |
| GET | `/api/support/{id}/attachments/{index}` | владелец/STAFF | скачать вложение |
| POST | `/api/profile/power-of-attorney` | CUSTOMER | загрузить PDF доверенности |
| GET | `/api/profile/power-of-attorney` | CUSTOMER | получить PDF |
| GET | `/api/arshin?number=30053-05` | CUSTOMER/STAFF | прокси ФГИС «Аршин» |
| POST | `/api/admin/legacy-import` | STAFF | однократный импорт localStorage |

Ошибки:

```json
{ "code": "VALIDATION_ERROR", "message": "Укажите ИНН организации", "field": "inn" }
```

## Прокси ФГИС «Аршин»

`ArshinService` повторяет поведение старого `server.js`:

- `RestClient`, таймаут 15 секунд;
- кэш ответов 30 минут, не более 500 записей;
- ограничение 30 запросов в минуту с одного IP (иначе 429);
- формат номера `12345-06`;
- ответ 404 с подсказками, 502/504 при недоступности внешнего сервиса.

## Тесты

```bash
mvn test
```

Проверяется:

- создание заявки заказчиком;
- заказчик видит только свои заявки и не может открыть чужую (403);
- сотрудник меняет статус, заказчик видит новый статус;
- заказчик не может менять статус (403), сотрудник не может создавать заявку (403);
- без сессии — 401; ИНН с неверным контрольным числом — 400;
- обращения: создание, закрытие сотрудником, запрет чужих обращений.

Тесты поднимают настоящий Spring-контекст и H2 в памяти, MockMvc ходит через
фильтры безопасности. Mockito не используется.

## PostgreSQL

Схема хранится в Flyway и переносима между H2 и PostgreSQL. Переключение — профилем:

```bash
# создать БД и пользователя заранее
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Параметры в `application-postgres.yml` читаются из переменных окружения:

```bash
DB_URL=jdbc:postgresql://localhost:5432/vniim
DB_USER=vniim
DB_PASSWORD=********
```

Для локального профиля (`application.yml`) задайте пароль сотрудника:

```bash
APP_ADMIN_PASSWORD=********
```

Ничего в коде менять не нужно; `spring.jpa.hibernate.ddl-auto=validate` проверит схему.

## Параллельная работа на портах 3000/3001

Пока фронтенд открыт на старых портах, `store.js` автоматически использует
`http://localhost:8080` как базу API. CORS в `WebConfig` разрешает
`http://localhost:3000`, `http://localhost:3001` и `http://localhost:8080`
с `allowCredentials=true`. После перевода на 8080 запросы идут same-origin,
и CORS фактически не нужен.

Можно переопределить базу API вручную до загрузки `store.js`:

```html
<script>window.VNIIM_API_BASE = 'http://localhost:8080';</script>
```

Если нужно одновременно держать открытыми оба кабинета в одном браузере, используйте
разные имена хоста: заказчик — `http://localhost:8080/customer/`, сотрудник —
`http://127.0.0.1:8080/staff/`. Cookie привязаны к хосту, поэтому сессии не перекрывают
друг друга. На одном и том же хосте используется один `JSESSIONID`, и вход вторым
пользователем меняет роль текущей сессии.

## Перенос данных из localStorage (однократно)

Пароли перенести нельзя: в старом кабинете был PBKDF2 в браузере, в новом — BCrypt
на сервере. Поэтому заказчики регистрируются заново с той же почтой, а заявки
и обращения привязываются к email.

### Шаг 1. Экспорт из старого браузера

1. Откройте старый кабинет заказчика, например `http://localhost:3000`.
2. F12 → Console.
3. Вставьте содержимое `tools/export-localstorage.js` и нажмите Enter.
4. Скачается `poverka-export.json`. В нём заявки, обращения и статусы, которые
   сотрудник менял в старом кабинете.

Экспортируются ключи `poverka.orders`, `poverka.support`, `poverka.users`
и переопределения статусов `vniim.work.statuses` / `vniim.work.supportStatuses`.
Пароли и файлы из IndexedDB не экспортируются.

### Шаг 2. Регистрация заказчиков

В новом кабинете зарегистрируйте каждого заказчика с тем же email и ИНН.
Пароль задайте новый.

### Шаг 3. Импорт

В корне проекта (нужен Node.js 18+):

```bash
node tools/import-legacy.mjs C:\путь\poverka-export.json http://localhost:8080
```

По умолчанию скрипт входит как `operator` (пароль — из `APP_ADMIN_PASSWORD`).
Другие учётные данные:

```bash
VNIIM_LOGIN=operator VNIIM_PASSWORD=новый_пароль \
  node tools/import-legacy.mjs poverka-export.json http://localhost:8080
```

Скрипт вызывает `POST /api/admin/legacy-import` и печатает отчёт:
сколько заявок и обращений импортировано/пропущено и почему. Номера заявок
сохраняются, если не заняты; иначе генерируются новые. Вложения обращений
нужно приложить заново — в localStorage их не было, они лежали в IndexedDB.

Импорт идемпотентностью не обладает: повторный запуск создаст дубли.
Делайте его один раз на копии БД.

## Безопасность и ограничения

- CSRF отключён осознанно для учебного контура: API принимает JSON, cookie HttpOnly.
  Перед промышленной эксплуатацией включите CSRF (`CookieCsrfTokenRepository`)
  и передавайте токен из JS.
- `secure=false` у cookie — для локального HTTP. В проде включите HTTPS и `secure=true`.
- Демо-справочник организаций и демо-прайс — заглушки вместо ЕГРЮЛ и прайса института.
- Файлы хранятся на диске; для нескольких инстансов нужен общий volume или S3.
- Смена пароля, восстановление доступа и аудит действий — следующий этап.
- «Аршин» доступен только при наличии интернета; при недоступности кабинет
  показывает ошибку, но заявку можно заполнить вручную.

## Полезные команды

```bash
mvn clean test                 # тесты
mvn spring-boot:run            # запуск на 8080
mvn clean package              # сборка jar
java -jar target/lk-1.0.0.jar  # запуск jar
```

Остановить приложение — `Ctrl+C`.
