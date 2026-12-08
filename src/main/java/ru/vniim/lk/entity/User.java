package ru.vniim.lk.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String username;

    @Column(unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    private String name;

    @Column(name = "full_name", length = 500)
    private String fullName;

    @Column(unique = true, length = 12)
    private String inn;

    private String kpp;
    private String ogrn;
    private String kind;
    private String address;
    private String phone;

    @Column(name = "person_name", length = 120)
    private String personName;

    @Column(length = 120)
    private String position;

    @Column(name = "mchd_number", length = 64)
    private String mchdNumber;

    @Column(name = "mchd_date")
    private LocalDate mchdDate;

    @Column(name = "mchd_center", length = 200)
    private String mchdCenter;

    @Column(name = "power_file_name")
    private String powerFileName;

    @Column(name = "power_file_size")
    private Long powerFileSize;

    @Column(name = "power_file_path", length = 500)
    private String powerFilePath;

    @Column(name = "power_file_saved_at")
    private Instant powerFileSavedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getInn() {
        return inn;
    }

    public void setInn(String inn) {
        this.inn = inn;
    }

    public String getKpp() {
        return kpp;
    }

    public void setKpp(String kpp) {
        this.kpp = kpp;
    }

    public String getOgrn() {
        return ogrn;
    }

    public void setOgrn(String ogrn) {
        this.ogrn = ogrn;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPersonName() {
        return personName;
    }

    public void setPersonName(String personName) {
        this.personName = personName;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getMchdNumber() {
        return mchdNumber;
    }

    public void setMchdNumber(String mchdNumber) {
        this.mchdNumber = mchdNumber;
    }

    public LocalDate getMchdDate() {
        return mchdDate;
    }

    public void setMchdDate(LocalDate mchdDate) {
        this.mchdDate = mchdDate;
    }

    public String getMchdCenter() {
        return mchdCenter;
    }

    public void setMchdCenter(String mchdCenter) {
        this.mchdCenter = mchdCenter;
    }

    public String getPowerFileName() {
        return powerFileName;
    }

    public void setPowerFileName(String powerFileName) {
        this.powerFileName = powerFileName;
    }

    public Long getPowerFileSize() {
        return powerFileSize;
    }

    public void setPowerFileSize(Long powerFileSize) {
        this.powerFileSize = powerFileSize;
    }

    public String getPowerFilePath() {
        return powerFilePath;
    }

    public void setPowerFilePath(String powerFilePath) {
        this.powerFilePath = powerFilePath;
    }

    public Instant getPowerFileSavedAt() {
        return powerFileSavedAt;
    }

    public void setPowerFileSavedAt(Instant powerFileSavedAt) {
        this.powerFileSavedAt = powerFileSavedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
