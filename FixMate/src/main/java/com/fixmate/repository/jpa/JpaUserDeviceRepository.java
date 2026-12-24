package com.fixmate.repository.jpa;

import com.fixmate.domain.UserDevice;
import com.fixmate.repository.UserDeviceRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaUserDeviceRepository implements UserDeviceRepository {

    private final SpringDataUserDeviceRepository springDataUserDeviceRepository;
    private final SpringDataUserRepository springDataUserRepository;
    private final SpringDataDeviceRepository springDataDeviceRepository;

    public JpaUserDeviceRepository(
            SpringDataUserDeviceRepository springDataUserDeviceRepository,
            SpringDataUserRepository springDataUserRepository,
            SpringDataDeviceRepository springDataDeviceRepository
    ) {
        this.springDataUserDeviceRepository = Objects.requireNonNull(
                springDataUserDeviceRepository,
                "springDataUserDeviceRepository must not be null"
        );
        this.springDataUserRepository = Objects.requireNonNull(
                springDataUserRepository,
                "springDataUserRepository must not be null"
        );
        this.springDataDeviceRepository = Objects.requireNonNull(
                springDataDeviceRepository,
                "springDataDeviceRepository must not be null"
        );
    }

    @Override
    @Transactional
    public UserDevice save(UserDevice userDevice) {
        Objects.requireNonNull(userDevice, "userDevice must not be null");
        UserEntity userRef = springDataUserRepository.getReferenceById(userDevice.getUserId());
        DeviceEntity deviceRef = springDataDeviceRepository.getReferenceById(userDevice.getDevice().getId());

        UserDeviceEntity entity = new UserDeviceEntity(
                userDevice.getId(),
                userRef,
                deviceRef,
                userDevice.getSerialNumber(),
                userDevice.getCreatedAt()
        );
        UserDeviceEntity saved = springDataUserDeviceRepository.saveAndFlush(entity);
        return new UserDevice(
                saved.getId(),
                userDevice.getUserId(),
                userDevice.getDevice(),
                saved.getSerialNumber(),
                saved.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDevice> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return springDataUserDeviceRepository.findById(id).map(UserDeviceEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDevice> findAllByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return springDataUserDeviceRepository.findAllByUserIdOrderByIdAsc(userId).stream()
                .map(UserDeviceEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return false;
        }
        return springDataUserDeviceRepository.existsByDeviceId(deviceId);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (id == null || !springDataUserDeviceRepository.existsById(id)) {
            return false;
        }
        springDataUserDeviceRepository.deleteById(id);
        return true;
    }
}
