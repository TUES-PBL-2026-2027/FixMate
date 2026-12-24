package com.fixmate.repository.jpa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataUserDeviceRepository extends JpaRepository<UserDeviceEntity, Long> {

    List<UserDeviceEntity> findAllByUserIdOrderByIdAsc(Long userId);

    boolean existsByDeviceId(Long deviceId);
}
