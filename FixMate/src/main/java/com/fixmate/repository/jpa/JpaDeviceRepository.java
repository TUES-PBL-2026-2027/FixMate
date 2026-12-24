package com.fixmate.repository.jpa;

import com.fixmate.domain.Device;
import com.fixmate.repository.DeviceRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaDeviceRepository implements DeviceRepository {

    private final SpringDataDeviceRepository springDataDeviceRepository;

    public JpaDeviceRepository(SpringDataDeviceRepository springDataDeviceRepository) {
        this.springDataDeviceRepository = Objects.requireNonNull(
                springDataDeviceRepository,
                "springDataDeviceRepository must not be null"
        );
    }

    @Override
    @Transactional
    public Device save(Device device) {
        Objects.requireNonNull(device, "device must not be null");
        DeviceEntity saved = springDataDeviceRepository.saveAndFlush(DeviceEntity.fromDomain(device));
        return saved.toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Device> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return springDataDeviceRepository.findById(id).map(DeviceEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Device> findAll() {
        return springDataDeviceRepository.findAllByOrderByIdAsc().stream()
                .map(DeviceEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByBrandAndModel(String brand, String model) {
        if (brand == null || model == null) {
            return false;
        }
        return springDataDeviceRepository.existsByBrandIgnoreCaseAndModelIgnoreCase(brand, model);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByBrandAndModelExcludingId(String brand, String model, Long excludedId) {
        if (brand == null || model == null || excludedId == null) {
            return false;
        }
        return springDataDeviceRepository.existsByBrandIgnoreCaseAndModelIgnoreCaseAndIdNot(brand, model, excludedId);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (id == null || !springDataDeviceRepository.existsById(id)) {
            return false;
        }
        springDataDeviceRepository.deleteById(id);
        return true;
    }
}
