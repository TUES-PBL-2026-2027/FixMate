package com.fixmate.repository.jpa;

import com.fixmate.domain.UserDevice;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "user_devices")
public class UserDeviceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private DeviceEntity device;

    @Column(name = "serial_number", columnDefinition = "TEXT")
    private String serialNumber;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserDeviceEntity() {
        // Required by JPA/Hibernate to instantiate entities via reflection.
    }

    public UserDeviceEntity(Long id, UserEntity user, DeviceEntity device, String serialNumber, Instant createdAt) {
        this.id = id;
        this.user = user;
        this.device = device;
        this.serialNumber = serialNumber;
        this.createdAt = createdAt;
    }

    public UserDevice toDomain() {
        return new UserDevice(id, user.getId(), device.toDomain(), serialNumber, createdAt);
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public DeviceEntity getDevice() {
        return device;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
