package ru.vniim.lk.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import ru.vniim.lk.entity.User;
import ru.vniim.lk.exception.ApiException;
import ru.vniim.lk.repository.UserRepository;

@Service
public class ProfileService {

    private static final long MAX_PDF_SIZE = 10L * 1024 * 1024;

    private final UserRepository userRepository;
    private final StorageService storageService;

    public ProfileService(UserRepository userRepository, StorageService storageService) {
        this.userRepository = userRepository;
        this.storageService = storageService;
    }

    public record PowerFile(Resource resource, String name, long size) {
    }

    @Transactional
    public void savePowerFile(User user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Выберите PDF-файл доверенности.", "file");
        }
        String name = StorageService.safeName(file.getOriginalFilename());
        boolean looksPdf = "application/pdf".equalsIgnoreCase(file.getContentType())
                || name.toLowerCase().endsWith(".pdf");
        if (!looksPdf) {
            throw ApiException.badRequest("Нужен файл в формате PDF.", "file");
        }
        if (file.getSize() > MAX_PDF_SIZE) {
            throw ApiException.badRequest("Файл больше 10 МБ — приложите версию меньшего размера.", "file");
        }
        try {
            byte[] bytes = file.getBytes();
            String head = new String(bytes, 0, Math.min(5, bytes.length), StandardCharsets.ISO_8859_1);
            if (!"%PDF-".equals(head)) {
                throw ApiException.badRequest("Файл не похож на PDF — проверьте документ.", "file");
            }
            int from = Math.max(0, bytes.length - 2048);
            String tail = new String(bytes, from, bytes.length - from, StandardCharsets.ISO_8859_1);
            if (!tail.contains("%%EOF")) {
                throw ApiException.badRequest("PDF повреждён: не найден признак завершения документа.", "file");
            }
        } catch (IOException ex) {
            throw ApiException.badRequest("Не удалось прочитать файл.", "file");
        }

        String oldPath = user.getPowerFilePath();
        String path = storageService.store("users/" + user.getId(), name, file);
        user.setPowerFileName(name);
        user.setPowerFileSize(file.getSize());
        user.setPowerFilePath(path);
        user.setPowerFileSavedAt(Instant.now());
        userRepository.save(user);
        if (oldPath != null && !oldPath.equals(path)) {
            storageService.deleteQuietly(oldPath);
        }
    }

    @Transactional(readOnly = true)
    public PowerFile powerFile(User user) {
        if (user.getPowerFilePath() == null) {
            throw ApiException.notFound("Доверенность ещё не прикреплена.");
        }
        Path path = storageService.resolve(user.getPowerFilePath());
        if (!Files.isRegularFile(path)) {
            throw ApiException.notFound("Файл доверенности не найден на сервере.");
        }
        return new PowerFile(new FileSystemResource(path), user.getPowerFileName(), user.getPowerFileSize());
    }
}
