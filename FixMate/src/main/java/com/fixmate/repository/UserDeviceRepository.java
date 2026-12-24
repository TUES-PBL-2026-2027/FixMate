package com.fixmate.repository;

import com.fixmate.domain.UserDevice;
import java.util.List;
import java.util.Optional;

public interface UserDeviceRepository {

    UserDevice save(UserDevice userDevice);

    Optional<UserDevice> findById(Long id);

    List<UserDevice> findAllByUserId(Long userId);

    boolean existsByDeviceId(Long deviceId);

    boolean deleteById(Long id);
}
