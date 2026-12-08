package ru.vniim.lk.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.vniim.lk.dto.CustomerResponse;
import ru.vniim.lk.dto.OrderCreateRequest;
import ru.vniim.lk.dto.OrderItemRequest;
import ru.vniim.lk.dto.OrderItemResponse;
import ru.vniim.lk.dto.OrderResponse;
import ru.vniim.lk.dto.TransportRequest;
import ru.vniim.lk.dto.TransportResponse;
import ru.vniim.lk.dto.LegacyImportRequest;
import ru.vniim.lk.entity.Order;
import ru.vniim.lk.entity.OrderItem;
import ru.vniim.lk.entity.OrderStatus;
import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.exception.ApiException;
import ru.vniim.lk.repository.OrderRepository;

@Service
public class OrderService {

    private static final int MAX_SERIALS = 30;

    private final OrderRepository orderRepository;
    private final PriceService priceService;

    public OrderService(OrderRepository orderRepository, PriceService priceService) {
        this.orderRepository = orderRepository;
        this.priceService = priceService;
    }

    @Transactional
    public OrderResponse create(User customer, OrderCreateRequest request) {
        requireCustomer(customer);
        Instant now = Instant.now();
        Order order = buildOrder(customer, request, now);
        order.setNumber(nextNumber());
        order.setStatus(OrderStatus.RECEIVED);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setStatusUpdatedAt(null);
        Order saved = orderRepository.save(order);
        return toResponse(saved);
    }

    private Order buildOrder(User customer, OrderCreateRequest request, Instant now) {
        if (request.items() == null || request.items().isEmpty()) {
            throw ApiException.badRequest("Добавьте хотя бы одно средство измерений.", "items");
        }

        String workType = "kalibrovka".equals(request.workType()) ? "kalibrovka" : "poverka";
        String requestType = oneOf(request.requestType(), "once", "contract", "offer")
                ? request.requestType() : "once";
        String phone = ValidationUtils.normalizePhone(request.contactPhone());
        if (phone == null) {
            throw ApiException.badRequest("Укажите контактный телефон: +7 (999) 123-45-67.", "contactPhone");
        }

        Order order = new Order();
        order.setCustomer(customer);
        order.setWorkType(workType);
        order.setRequestType(requestType);
        order.setContactName(request.contactName().trim());
        order.setContactEmail(request.contactEmail().trim().toLowerCase(Locale.ROOT));
        order.setContactPhone(phone);
        order.setComment(request.comment() == null ? "" : request.comment().trim());

        order.setCustomerName(customer.getName());
        order.setCustomerFullName(customer.getFullName());
        order.setCustomerInn(customer.getInn());
        order.setCustomerKpp(customer.getKpp());
        order.setCustomerOgrn(customer.getOgrn());
        order.setCustomerAddress(customer.getAddress());
        order.setCustomerPersonName(customer.getPersonName());
        order.setCustomerPosition(customer.getPosition());
        order.setCustomerMchdNumber(customer.getMchdNumber());
        order.setCustomerMchdDate(customer.getMchdDate());
        order.setCustomerMchdCenter(customer.getMchdCenter());

        int line = 1;
        for (OrderItemRequest raw : request.items()) {
            order.addItem(toItem(raw, workType, line++));
        }
        order.setUpdatedAt(now);
        return order;
    }

    private OrderItem toItem(OrderItemRequest raw, String orderWorkType, int lineNo) {
        String name = raw.name() == null ? "" : raw.name().trim();
        if (name.length() < 2 || name.length() > 200) {
            throw ApiException.badRequest("Строка " + lineNo + ": укажите наименование СИ (2–200 символов).", "items");
        }

        List<String> serials = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (raw.serials() != null) {
            for (String value : raw.serials()) {
                String serial = value == null ? "" : value.trim();
                if (serial.isEmpty()) {
                    continue;
                }
                if (serial.length() > 60) {
                    throw ApiException.badRequest("Строка " + lineNo + ": заводской номер — не длиннее 60 символов.", "items");
                }
                String key = serial.toLowerCase(Locale.ROOT);
                if (!seen.add(key)) {
                    throw ApiException.badRequest("Строка " + lineNo + ": заводской номер " + serial + " указан дважды.", "items");
                }
                serials.add(serial);
            }
        }
        if (serials.isEmpty()) {
            throw ApiException.badRequest("Строка " + lineNo + ": укажите хотя бы один заводской номер СИ.", "items");
        }
        if (serials.size() > MAX_SERIALS) {
            throw ApiException.badRequest("Строка " + lineNo + ": не больше " + MAX_SERIALS + " заводских номеров.", "items");
        }

        String service = "kalibrovka".equals(raw.service()) ? "kalibrovka" : orderWorkType;
        String year = trim(raw.year());
        if (!year.isEmpty() && !year.matches("^(19[5-9]\\d|20\\d{2})$")) {
            throw ApiException.badRequest("Строка " + lineNo + ": год выпуска указывается четырьмя цифрами.", "items");
        }

        String regNumber = trim(raw.regNumber());
        if (!regNumber.isEmpty() && !regNumber.matches("^\\d{5}-\\d{2}$")) {
            throw ApiException.badRequest("Строка " + lineNo + ": номер гос. реестра указывается в формате 12345-06.", "items");
        }

        int qtySets = parseQtySets(raw.qtySets(), lineNo);

        String transferMethod = oneOf(raw.transferMethod(), "pickup", "transport", "onsite")
                ? raw.transferMethod() : "pickup";
        TransportRequest transport = raw.transport();
        String company = transport == null ? "" : trim(transport.company());
        LocalDate delivery = ValidationUtils.parseDate(
                transport == null ? null : transport.deliveryDate(),
                "items", "Строка " + lineNo + ": проверьте дату доставки СИ.");
        LocalDate pickup = ValidationUtils.parseDate(
                transport == null ? null : transport.pickupDate(),
                "items", "Строка " + lineNo + ": проверьте дату вывоза СИ.");
        if (delivery != null && pickup != null && pickup.isBefore(delivery)) {
            throw ApiException.badRequest("Строка " + lineNo + ": дата вывоза не может быть раньше даты доставки.", "items");
        }
        if ("transport".equals(transferMethod) && company.isEmpty()) {
            throw ApiException.badRequest("Строка " + lineNo + ": укажите транспортную компанию.", "items");
        }
        String edoId = transport == null ? "" : trim(transport.edoId());

        OrderItem item = new OrderItem();
        item.setLineNo(lineNo);
        item.setName(name);
        item.setType(trim(raw.type()));
        item.setModification(trim(raw.modification()));
        item.setQtySets(qtySets);
        item.setSerials(serials);
        item.setService(service);
        item.setUnitPrice(priceService.unitPrice(raw.areaId(), service));
        item.setYear(year);
        item.setRegNumber(regNumber);
        item.setAreaId(trim(raw.areaId()));
        item.setAccuracyClass(trim(raw.accuracyClass()));
        item.setRange(trim(raw.range()));
        item.setCompleteness(trim(raw.completeness()));
        item.setVerificationType("primary".equals(raw.verificationType()) ? "primary" : "periodic");
        item.setEtalon(raw.etalon());
        item.setAttested(raw.attested());
        item.setTransferMethod(transferMethod);
        item.setTransportCompany(company.isEmpty() ? null : company);
        item.setTransportDeliveryDate(delivery);
        item.setTransportPickupDate(pickup);
        item.setTransportEdoId(edoId.isEmpty() ? null : edoId);
        item.setUrgency(oneOf(raw.urgency(), "1", "2", "4", "10") ? raw.urgency() : "normal");
        item.setManufacturer(trim(raw.manufacturer()));
        item.setMpi(trim(raw.mpi()));
        return item;
    }

    private int parseQtySets(String raw, int lineNo) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < 0 || value > 500) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException ex) {
            throw ApiException.badRequest("Строка " + lineNo + ": количество наборов — целое число от 0 до 500.", "items");
        }
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(User user) {
        List<Order> orders = user.getRole() == Role.STAFF
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByCustomerIdOrderByCreatedAtDesc(user.getId());
        return orders.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id, User user) {
        Order order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> ApiException.notFound("Заявка не найдена."));
        requireAccess(order, user);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Order order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> ApiException.notFound("Заявка не найдена."));
        Instant now = Instant.now();
        order.setStatus(status);
        order.setStatusUpdatedAt(now);
        order.setUpdatedAt(now);
        return toResponse(order);
    }

    @Transactional
    public Order importOrder(User customer, LegacyImportRequest.LegacyOrder legacy) {
        OrderCreateRequest request = new OrderCreateRequest(
                legacy.workType(),
                legacy.requestType(),
                legacy.contactName(),
                legacy.contactEmail(),
                legacy.contactPhone(),
                legacy.comment(),
                legacy.items()
        );
        Instant createdAt = legacy.createdAt() == null ? Instant.now() : legacy.createdAt();
        Order order = buildOrder(customer, request, createdAt);
        if (legacy.number() != null && !legacy.number().isBlank()
                && !orderRepository.existsByNumber(legacy.number())) {
            order.setNumber(legacy.number());
        } else {
            order.setNumber(nextNumber());
        }
        OrderStatus status = mapStatus(legacy.status());
        order.setStatus(status);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        order.setStatusUpdatedAt(status == OrderStatus.RECEIVED ? null : createdAt);
        return orderRepository.save(order);
    }

    private OrderStatus mapStatus(String raw) {
        if (raw == null) {
            return OrderStatus.RECEIVED;
        }
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "in_progress" -> OrderStatus.IN_PROGRESS;
            case "done", "cancelled" -> OrderStatus.DONE;
            default -> OrderStatus.RECEIVED;
        };
    }

    private synchronized String nextNumber() {
        String prefix = "ЗЗ-" + Year.now().getValue() + "-";
        Optional<Order> last = orderRepository.findTopByNumberStartingWithOrderByNumberDesc(prefix);
        int next = last.map(order -> parseSequence(order.getNumber())).orElse(0) + 1;
        return prefix + String.format("%04d", next);
    }

    private int parseSequence(String number) {
        try {
            return Integer.parseInt(number.substring(number.lastIndexOf('-') + 1));
        } catch (RuntimeException ex) {
            return 0;
        }
    }

    private void requireCustomer(User user) {
        if (user.getRole() != Role.CUSTOMER) {
            throw ApiException.forbidden("Заявки создают только заказчики.");
        }
    }

    private void requireAccess(Order order, User user) {
        if (user.getRole() != Role.STAFF && !order.getCustomer().getId().equals(user.getId())) {
            throw ApiException.forbidden("Заявка принадлежит другому заказчику.");
        }
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream().map(this::toItemResponse).toList();
        CustomerResponse customer = new CustomerResponse(
                order.getCustomerName(),
                order.getCustomerFullName(),
                null,
                order.getCustomerInn(),
                order.getCustomerKpp(),
                order.getCustomerOgrn(),
                order.getCustomerAddress(),
                order.getCustomerPersonName(),
                order.getCustomerPosition(),
                order.getCustomerMchdNumber(),
                order.getCustomerMchdDate(),
                order.getCustomerMchdCenter()
        );
        return new OrderResponse(
                order.getId(),
                order.getNumber(),
                order.getWorkType(),
                order.getRequestType(),
                order.getContactName(),
                order.getContactEmail(),
                order.getContactPhone(),
                order.getComment(),
                order.getStatus().getValue(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getStatusUpdatedAt(),
                customer,
                items,
                items.size(),
                order.siCount(),
                order.total()
        );
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        boolean hasTransport = item.getTransportCompany() != null
                || item.getTransportDeliveryDate() != null
                || item.getTransportPickupDate() != null
                || item.getTransportEdoId() != null;
        TransportResponse transport = hasTransport
                ? new TransportResponse(
                item.getTransportCompany(),
                item.getTransportDeliveryDate() == null ? null : item.getTransportDeliveryDate().toString(),
                item.getTransportPickupDate() == null ? null : item.getTransportPickupDate().toString(),
                item.getTransportEdoId())
                : null;
        BigDecimal total = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getSerials().size()));
        return new OrderItemResponse(
                item.getId(),
                item.getName(),
                item.getType(),
                item.getModification(),
                item.getQtySets(),
                item.getSerials().size(),
                List.copyOf(item.getSerials()),
                item.getService(),
                item.getUnitPrice(),
                total,
                item.getYear(),
                item.getRegNumber(),
                item.getAreaId(),
                item.getAccuracyClass(),
                item.getRange(),
                item.getCompleteness(),
                item.getVerificationType(),
                item.isEtalon(),
                item.isAttested(),
                item.getTransferMethod(),
                transport,
                item.getUrgency(),
                item.getManufacturer(),
                item.getMpi()
        );
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean oneOf(String value, String... options) {
        if (value == null) {
            return false;
        }
        for (String option : options) {
            if (option.equals(value)) {
                return true;
            }
        }
        return false;
    }
}
