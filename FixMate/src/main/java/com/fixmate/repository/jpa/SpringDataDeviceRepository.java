package com.fixmate.repository.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDeviceRepository extends JpaRepository<DeviceEntity, Long> {

    List<DeviceEntity> findAllByOrderByIdAsc();

    boolean existsByBrandIgnoreCaseAndModelIgnoreCase(String brand, String model);

    boolean existsByBrandIgnoreCaseAndModelIgnoreCaseAndIdNot(String brand, String model, Long id);
}
