package ru.vniim.lk.service;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import ru.vniim.lk.config.AppProperties;
import ru.vniim.lk.dto.ArshinItem;
import ru.vniim.lk.exception.ApiException;

@Service
public class ArshinService {

    private static final Logger log = LoggerFactory.getLogger(ArshinService.class);

    public record LookupResult(boolean found, ArshinItem item, List<String> suggestions) {
    }

    private record CacheEntry(Instant savedAt, LookupResult value) {
    }

    private static final class RateWindow {
        private int count;
        private long resetAt;

        RateWindow(long resetAt) {
            this.resetAt = resetAt;
        }
    }

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AppProperties.Arshin properties;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Map<String, RateWindow> rateWindows = new ConcurrentHashMap<>();

    public ArshinService(RestClient arshinRestClient, ObjectMapper objectMapper, AppProperties appProperties) {
        this.restClient = arshinRestClient;
        this.objectMapper = objectMapper;
        this.properties = appProperties.getArshin();
    }

    public LookupResult lookup(String rawNumber, String clientKey) {
        String number = rawNumber == null ? "" : rawNumber.trim();
        if (!number.matches("^\\d{5}-\\d{2}$")) {
            throw ApiException.badRequest("Регистрационный номер указывается в формате 12345-06.", "number");
        }
        if (!tryAcquire(clientKey)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Слишком много запросов. Подождите минуту.");
        }

        CacheEntry cached = cache.get(number);
        if (cached != null && Duration.between(cached.savedAt(), Instant.now())
                .compareTo(properties.getCacheTtl()) < 0) {
            return cached.value();
        }

        LookupResult result = fetch(number);
        if (cache.size() >= properties.getCacheMaxEntries() && !cache.containsKey(number)) {
            String first = cache.keySet().stream().findFirst().orElse(null);
            if (first != null) {
                cache.remove(first);
            }
        }
        cache.put(number, new CacheEntry(Instant.now(), result));
        return result;
    }

    private LookupResult fetch(String number) {
        String url = properties.getBaseUrl()
                + "?rows=10&fl=*&q=" + URLEncoder.encode(number, StandardCharsets.UTF_8);
        String body;
        try {
            body = restClient.get().uri(URI.create(url)).retrieve().body(String.class);
        } catch (ResourceAccessException ex) {
            log.warn("Аршин недоступен: {}", ex.getMessage());
            throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "ARSHIN_UNAVAILABLE",
                    "ФГИС «Аршин» не отвечает. Попробуйте позже.");
        } catch (RestClientResponseException ex) {
            log.warn("Аршин вернул HTTP {}", ex.getStatusCode().value());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ARSHIN_ERROR",
                    "ФГИС «Аршин» вернул ошибку " + ex.getStatusCode().value() + ".");
        } catch (RuntimeException ex) {
            log.warn("Ошибка запроса к Аршину: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ARSHIN_ERROR",
                    "Не удалось получить данные из ФГИС «Аршин».");
        }

        try {
            JsonNode root = objectMapper.readTree(body == null ? "{}" : body);
            JsonNode docs = root.path("response").path("docs");
            JsonNode exact = null;
            if (docs.isArray()) {
                for (JsonNode doc : docs) {
                    if (number.equalsIgnoreCase(doc.path("number").asText(""))) {
                        exact = doc;
                        break;
                    }
                }
            }
            if (exact != null) {
                return new LookupResult(true, normalize(exact), List.of());
            }
            List<String> suggestions = new ArrayList<>();
            if (docs.isArray()) {
                for (JsonNode doc : docs) {
                    if (suggestions.size() >= 3) {
                        break;
                    }
                    String value = doc.path("number").asText("");
                    if (!value.isBlank()) {
                        suggestions.add(value);
                    }
                }
            }
            return new LookupResult(false, null, suggestions);
        } catch (Exception ex) {
            log.warn("Некорректный ответ Аршина: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ARSHIN_BAD_RESPONSE",
                    "ФГИС «Аршин» вернул ответ в неизвестном формате.");
        }
    }

    private ArshinItem normalize(JsonNode doc) {
        int mpiMonths = 0;
        try {
            JsonNode mpis = objectMapper.readTree(doc.path("j_mpis").asText("[]"));
            if (mpis.isArray() && !mpis.isEmpty()) {
                mpiMonths = mpis.get(0).path("mpi").asInt(0);
            }
        } catch (Exception ignored) {
            // Поле необязательное.
        }

        String approvedAt = "";
        try {
            JsonNode history = objectMapper.readTree(doc.path("j_history").asText("[]"));
            if (history.isArray() && !history.isEmpty()) {
                String value = history.get(0).path("ver_date_start").asText("");
                approvedAt = value.length() > 10 ? value.substring(0, 10) : value;
            }
        } catch (Exception ignored) {
            // Поле необязательное.
        }

        String notation = doc.path("notation").asText("");
        if ("Нет данных".equals(notation)) {
            notation = "";
        }
        JsonNode actual = doc.get("is_actual");
        boolean isActual = actual == null || actual.isNull() || actual.asBoolean(true);

        return new ArshinItem(
                doc.path("number").asText(""),
                doc.path("title").asText(""),
                notation,
                doc.path("manufacturers").asText(""),
                monthsText(mpiMonths),
                approvedAt,
                isActual,
                doc.path("mit_uuid").asText("")
        );
    }

    private String monthsText(int months) {
        if (months <= 0) {
            return "";
        }
        if (months % 12 == 0) {
            return months / 12 + " г.";
        }
        return months + " мес.";
    }

    private boolean tryAcquire(String clientKey) {
        long now = System.currentTimeMillis();
        RateWindow window = rateWindows.computeIfAbsent(clientKey, key -> new RateWindow(now + 60_000));
        synchronized (window) {
            if (now > window.resetAt) {
                window.count = 0;
                window.resetAt = now + 60_000;
            }
            window.count += 1;
            if (rateWindows.size() > 10_000) {
                rateWindows.clear();
            }
            return window.count <= properties.getRateLimitPerMinute();
        }
    }
}
