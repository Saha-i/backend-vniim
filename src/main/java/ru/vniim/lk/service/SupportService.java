package ru.vniim.lk.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import ru.vniim.lk.dto.AttachmentResponse;
import ru.vniim.lk.dto.CustomerResponse;
import ru.vniim.lk.dto.LegacyImportRequest;
import ru.vniim.lk.dto.SupportCreateRequest;
import ru.vniim.lk.dto.SupportTicketResponse;
import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.SupportStatus;
import ru.vniim.lk.entity.SupportTicket;
import ru.vniim.lk.entity.TicketAttachment;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.exception.ApiException;
import ru.vniim.lk.repository.SupportTicketRepository;

@Service
public class SupportService {

    private static final int MAX_FILES = 5;
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final long MAX_TOTAL_SIZE = 25L * 1024 * 1024;

    private final SupportTicketRepository ticketRepository;
    private final StorageService storageService;

    public SupportService(SupportTicketRepository ticketRepository, StorageService storageService) {
        this.ticketRepository = ticketRepository;
        this.storageService = storageService;
    }

    public record AttachmentFile(Resource resource, String name, String contentType, long size) {
    }

    @Transactional
    public SupportTicketResponse create(User customer, SupportCreateRequest request, MultipartFile[] files) {
        requireCustomer(customer);
        List<MultipartFile> accepted = validateFiles(files);

        Instant now = Instant.now();
        SupportTicket ticket = new SupportTicket();
        ticket.setNumber(nextNumber());
        ticket.setCustomer(customer);
        ticket.setSubject(request.getSubject().trim());
        ticket.setMessage(request.getMessage().trim());
        ticket.setStatus(SupportStatus.NEW);
        ticket.setContactName(customer.getPersonName());
        ticket.setContactEmail(customer.getEmail());
        ticket.setContactPhone(customer.getPhone());
        ticket.setCustomerName(customer.getName());
        ticket.setCustomerInn(customer.getInn());
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticket.setStatusUpdatedAt(null);

        SupportTicket saved = ticketRepository.saveAndFlush(ticket);
        List<String> stored = new ArrayList<>();
        try {
            int index = 0;
            for (MultipartFile file : accepted) {
                String name = StorageService.safeName(file.getOriginalFilename());
                String path = storageService.store("tickets/" + saved.getId(), name, file);
                stored.add(path);
                TicketAttachment attachment = new TicketAttachment();
                attachment.setFileName(name);
                attachment.setContentType(contentTypeOf(file, name));
                attachment.setSize(file.getSize());
                attachment.setStoragePath(path);
                attachment.setLineNo(index++);
                saved.addAttachment(attachment);
            }
            return toResponse(ticketRepository.save(saved));
        } catch (RuntimeException ex) {
            stored.forEach(storageService::deleteQuietly);
            throw ex;
        }
    }

    private List<MultipartFile> validateFiles(MultipartFile[] files) {
        List<MultipartFile> result = new ArrayList<>();
        if (files == null) {
            return result;
        }
        long total = 0;
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String name = StorageService.safeName(file.getOriginalFilename());
            if (!isAllowed(file, name)) {
                throw ApiException.badRequest("Файл «" + name + "»: приложите фото, видео MP4/MOV или PDF.", "files");
            }
            if (file.getSize() > MAX_FILE_SIZE) {
                throw ApiException.badRequest("Файл «" + name + "» больше 10 МБ.", "files");
            }
            total += file.getSize();
            result.add(file);
        }
        if (result.size() > MAX_FILES) {
            throw ApiException.badRequest("Не больше " + MAX_FILES + " вложений в одном обращении.", "files");
        }
        if (total > MAX_TOTAL_SIZE) {
            throw ApiException.badRequest("Вложения весят больше 25 МБ — приложите файлы поменьше.", "files");
        }
        return result;
    }

    private boolean isAllowed(MultipartFile file, String name) {
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (type.startsWith("image/") || type.equals("application/pdf")
                || type.equals("video/mp4") || type.equals("video/quicktime")) {
            return true;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".pdf") || lower.endsWith(".mp4") || lower.endsWith(".mov")
                || lower.matches(".*\\.(jpg|jpeg|png|gif|webp|heic)$");
    }

    private String contentTypeOf(MultipartFile file, String name) {
        if (file.getContentType() != null && !file.getContentType().isBlank()) {
            return file.getContentType();
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lower.endsWith(".mp4")) {
            return "video/mp4";
        }
        if (lower.endsWith(".mov")) {
            return "video/quicktime";
        }
        return "application/octet-stream";
    }

    @Transactional(readOnly = true)
    public List<SupportTicketResponse> list(User user) {
        List<SupportTicket> tickets = user.getRole() == Role.STAFF
                ? ticketRepository.findAllByOrderByCreatedAtDesc()
                : ticketRepository.findByCustomerIdOrderByCreatedAtDesc(user.getId());
        return tickets.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SupportTicketResponse get(Long id, User user) {
        SupportTicket ticket = ticketRepository.findWithAttachmentsById(id)
                .orElseThrow(() -> ApiException.notFound("Обращение не найдено."));
        requireAccess(ticket, user);
        return toResponse(ticket);
    }

    @Transactional
    public SupportTicketResponse updateStatus(Long id, SupportStatus status) {
        SupportTicket ticket = ticketRepository.findWithAttachmentsById(id)
                .orElseThrow(() -> ApiException.notFound("Обращение не найдено."));
        Instant now = Instant.now();
        ticket.setStatus(status);
        ticket.setStatusUpdatedAt(now);
        ticket.setUpdatedAt(now);
        return toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public AttachmentFile attachment(Long ticketId, int index, User user) {
        SupportTicket ticket = ticketRepository.findWithAttachmentsById(ticketId)
                .orElseThrow(() -> ApiException.notFound("Обращение не найдено."));
        requireAccess(ticket, user);
        if (index < 0 || index >= ticket.getAttachments().size()) {
            throw ApiException.notFound("Вложение не найдено.");
        }
        TicketAttachment attachment = ticket.getAttachments().get(index);
        Path path = storageService.resolve(attachment.getStoragePath());
        if (!Files.isRegularFile(path)) {
            throw ApiException.notFound("Файл вложения не найден на сервере.");
        }
        return new AttachmentFile(new FileSystemResource(path), attachment.getFileName(),
                attachment.getContentType(), attachment.getSize());
    }

    @Transactional
    public SupportTicket importTicket(User customer, LegacyImportRequest.LegacyTicket legacy) {
        Instant createdAt = legacy.createdAt() == null ? Instant.now() : legacy.createdAt();
        SupportTicket ticket = new SupportTicket();
        ticket.setNumber(nextNumber());
        ticket.setCustomer(customer);
        ticket.setSubject(legacy.subject());
        ticket.setMessage(legacy.message());
        ticket.setStatus("closed".equalsIgnoreCase(legacy.status()) ? SupportStatus.CLOSED : SupportStatus.NEW);
        ticket.setContactName(customer.getPersonName());
        ticket.setContactEmail(customer.getEmail());
        ticket.setContactPhone(customer.getPhone());
        ticket.setCustomerName(customer.getName());
        ticket.setCustomerInn(customer.getInn());
        ticket.setCreatedAt(createdAt);
        ticket.setUpdatedAt(createdAt);
        ticket.setStatusUpdatedAt(ticket.getStatus() == SupportStatus.CLOSED ? createdAt : null);
        return ticketRepository.save(ticket);
    }

    private void requireCustomer(User user) {
        if (user.getRole() != Role.CUSTOMER) {
            throw ApiException.forbidden("Обращения создают только заказчики.");
        }
    }

    private void requireAccess(SupportTicket ticket, User user) {
        if (user.getRole() != Role.STAFF && !ticket.getCustomer().getId().equals(user.getId())) {
            throw ApiException.forbidden("Обращение принадлежит другому заказчику.");
        }
    }

    private synchronized String nextNumber() {
        String prefix = "ОБ-" + Year.now().getValue() + "-";
        Optional<SupportTicket> last = ticketRepository.findTopByNumberStartingWithOrderByNumberDesc(prefix);
        int next = last.map(ticket -> {
            try {
                return Integer.parseInt(ticket.getNumber().substring(ticket.getNumber().lastIndexOf('-') + 1));
            } catch (RuntimeException ex) {
                return 0;
            }
        }).orElse(0) + 1;
        return prefix + String.format("%04d", next);
    }

    public SupportTicketResponse toResponse(SupportTicket ticket) {
        CustomerResponse customer = new CustomerResponse(
                ticket.getCustomerName(),
                null,
                null,
                ticket.getCustomerInn(),
                null,
                null,
                null,
                ticket.getContactName(),
                null,
                null,
                null,
                null
        );
        List<AttachmentResponse> files = ticket.getAttachments().stream()
                .map(file -> new AttachmentResponse(file.getFileName(), file.getContentType(), file.getSize()))
                .toList();
        return new SupportTicketResponse(
                ticket.getId(),
                ticket.getNumber(),
                ticket.getSubject(),
                ticket.getMessage(),
                ticket.getStatus().getValue(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getStatusUpdatedAt(),
                customer,
                ticket.getContactName(),
                ticket.getContactEmail(),
                ticket.getContactPhone(),
                files
        );
    }
}
