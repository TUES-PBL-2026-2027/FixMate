package com.fixmate.repository;

import com.fixmate.domain.Device;
import java.util.List;
import java.util.Optional;

public interface DeviceRepository {

    Device save(Device device);

    Optional<Device> findById(Long id);

    List<Device> findAll();

    boolean existsByBrandAndModel(String brand, String model);

    boolean existsByBrandAndModelExcludingId(String brand, String model, Long excludedId);

    boolean deleteById(Long id);
}
