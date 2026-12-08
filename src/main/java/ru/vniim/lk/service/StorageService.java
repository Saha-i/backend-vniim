package ru.vniim.lk.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import jakarta.annotation.PostConstruct;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import ru.vniim.lk.config.AppProperties;
import ru.vniim.lk.exception.ApiException;

@Service
public class StorageService {

    private final Path root;

    public StorageService(AppProperties properties) {
        this.root = Paths.get(properties.getStorage().getDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    public String store(String relativeDir, String originalName, MultipartFile file) {
        String safeName = safeName(originalName);
        String extension = "";
        int dot = safeName.lastIndexOf('.');
        if (dot >= 0 && dot < safeName.length() - 1) {
            extension = safeName.substring(dot);
        }
        String relativePath = relativeDir + "/" + UUID.randomUUID() + extension;
        Path target = resolve(relativePath);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return relativePath;
        } catch (IOException ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "STORAGE_ERROR", "Не удалось сохранить файл. Попробуйте ещё раз.");
        }
    }

    public Path resolve(String relativePath) {
        Path result = root.resolve(relativePath).normalize();
        if (!result.startsWith(root)) {
            throw ApiException.badRequest("Некорректный путь к файлу.");
        }
        return result;
    }

    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException ignored) {
            // Файл мог быть удалён вручную — метаданные всё равно обновим.
        }
    }

    public static String safeName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "file";
        }
        String name = Paths.get(originalName).getFileName().toString();
        name = name.replaceAll("[\\r\\n\\t]", "_");
        return name.length() > 255 ? name.substring(0, 255) : name;
    }
}
