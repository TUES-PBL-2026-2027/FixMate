package com.fixmate.repository.jpa;

import com.fixmate.domain.Device;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "devices")
public class DeviceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, columnDefinition = "TEXT")
    private String name;

    @Column(name = "category", nullable = false, columnDefinition = "TEXT")
    private String category;

    @Column(name = "brand", nullable = false, columnDefinition = "TEXT")
    private String brand;

    @Column(name = "model", nullable = false, columnDefinition = "TEXT")
    private String model;

    @Column(name = "manual_text", columnDefinition = "TEXT")
    private String manualText;

    protected DeviceEntity() {
        // Required by JPA/Hibernate to instantiate entities via reflection.
    }

    public DeviceEntity(Long id, String name, String category, String brand, String model, String manualText) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.manualText = manualText;
    }

    public static DeviceEntity fromDomain(Device device) {
        return new DeviceEntity(
                device.getId(),
                device.getName(),
                device.getCategory(),
                device.getBrand(),
                device.getModel(),
                device.getManualText()
        );
    }

    public Device toDomain() {
        return new Device(id, name, category, brand, model, manualText);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getManualText() {
        return manualText;
    }
}
