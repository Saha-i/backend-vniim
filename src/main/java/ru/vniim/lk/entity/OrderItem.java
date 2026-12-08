package ru.vniim.lk.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 120)
    private String type;

    @Column(length = 120)
    private String modification;

    @Column(name = "qty_sets")
    private Integer qtySets;

    @Convert(converter = StringListConverter.class)
    @Column(nullable = false, columnDefinition = "TEXT")
    private List<String> serials = new ArrayList<>();

    @Column(nullable = false, length = 20)
    private String service;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private java.math.BigDecimal unitPrice;

    @Column(name = "release_year", length = 4)
    private String year;

    @Column(name = "reg_number", length = 20)
    private String regNumber;

    @Column(name = "area_id", length = 40)
    private String areaId;

    @Column(name = "accuracy_class", length = 60)
    private String accuracyClass;

    @Column(name = "range_value", length = 200)
    private String range;

    @Column(length = 200)
    private String completeness;

    @Column(name = "verification_type", length = 20)
    private String verificationType;

    @Column(nullable = false)
    private boolean etalon;

    @Column(nullable = false)
    private boolean attested;

    @Column(name = "transfer_method", length = 20)
    private String transferMethod;

    @Column(name = "transport_company", length = 200)
    private String transportCompany;

    @Column(name = "transport_delivery_date")
    private java.time.LocalDate transportDeliveryDate;

    @Column(name = "transport_pickup_date")
    private java.time.LocalDate transportPickupDate;

    @Column(name = "transport_edo_id", length = 100)
    private String transportEdoId;

    @Column(length = 20)
    private String urgency;

    @Column(length = 200)
    private String manufacturer;

    @Column(length = 40)
    private String mpi;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public int getLineNo() {
        return lineNo;
    }

    public void setLineNo(int lineNo) {
        this.lineNo = lineNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getModification() {
        return modification;
    }

    public void setModification(String modification) {
        this.modification = modification;
    }

    public Integer getQtySets() {
        return qtySets;
    }

    public void setQtySets(Integer qtySets) {
        this.qtySets = qtySets;
    }

    public List<String> getSerials() {
        return serials;
    }

    public void setSerials(List<String> serials) {
        this.serials = serials == null ? new ArrayList<>() : new ArrayList<>(serials);
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public java.math.BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(java.math.BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public String getRegNumber() {
        return regNumber;
    }

    public void setRegNumber(String regNumber) {
        this.regNumber = regNumber;
    }

    public String getAreaId() {
        return areaId;
    }

    public void setAreaId(String areaId) {
        this.areaId = areaId;
    }

    public String getAccuracyClass() {
        return accuracyClass;
    }

    public void setAccuracyClass(String accuracyClass) {
        this.accuracyClass = accuracyClass;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public String getCompleteness() {
        return completeness;
    }

    public void setCompleteness(String completeness) {
        this.completeness = completeness;
    }

    public String getVerificationType() {
        return verificationType;
    }

    public void setVerificationType(String verificationType) {
        this.verificationType = verificationType;
    }

    public boolean isEtalon() {
        return etalon;
    }

    public void setEtalon(boolean etalon) {
        this.etalon = etalon;
    }

    public boolean isAttested() {
        return attested;
    }

    public void setAttested(boolean attested) {
        this.attested = attested;
    }

    public String getTransferMethod() {
        return transferMethod;
    }

    public void setTransferMethod(String transferMethod) {
        this.transferMethod = transferMethod;
    }

    public String getTransportCompany() {
        return transportCompany;
    }

    public void setTransportCompany(String transportCompany) {
        this.transportCompany = transportCompany;
    }

    public java.time.LocalDate getTransportDeliveryDate() {
        return transportDeliveryDate;
    }

    public void setTransportDeliveryDate(java.time.LocalDate transportDeliveryDate) {
        this.transportDeliveryDate = transportDeliveryDate;
    }

    public java.time.LocalDate getTransportPickupDate() {
        return transportPickupDate;
    }

    public void setTransportPickupDate(java.time.LocalDate transportPickupDate) {
        this.transportPickupDate = transportPickupDate;
    }

    public String getTransportEdoId() {
        return transportEdoId;
    }

    public void setTransportEdoId(String transportEdoId) {
        this.transportEdoId = transportEdoId;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getMpi() {
        return mpi;
    }

    public void setMpi(String mpi) {
        this.mpi = mpi;
    }
}
