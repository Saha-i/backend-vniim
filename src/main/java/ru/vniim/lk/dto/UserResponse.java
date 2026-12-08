package ru.vniim.lk.dto;

import java.time.Instant;
import java.time.LocalDate;

import ru.vniim.lk.entity.Role;
import ru.vniim.lk.entity.User;

public record UserResponse(
        Long id,
        String login,
        String email,
        Role role,
        String name,
        String fullName,
        String inn,
        String kpp,
        String ogrn,
        String kind,
        String address,
        String phone,
        String personName,
        String position,
        String mchdNumber,
        LocalDate mchdDate,
        String mchdCenter,
        PowerFileResponse powerFile,
        Instant createdAt
) {

    public static UserResponse from(User user) {
        PowerFileResponse powerFile = user.getPowerFileName() == null
                ? null
                : new PowerFileResponse(user.getPowerFileName(), user.getPowerFileSize(), user.getPowerFileSavedAt());
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getName(),
                user.getFullName(),
                user.getInn(),
                user.getKpp(),
                user.getOgrn(),
                user.getKind(),
                user.getAddress(),
                user.getPhone(),
                user.getPersonName(),
                user.getPosition(),
                user.getMchdNumber(),
                user.getMchdDate(),
                user.getMchdCenter(),
                powerFile,
                user.getCreatedAt()
        );
    }
}
