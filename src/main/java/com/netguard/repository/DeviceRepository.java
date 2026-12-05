package com.netguard.repository;

import com.netguard.model.Device;
import com.netguard.model.DeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long>, JpaSpecificationExecutor<Device> {

    Optional<Device> findByIpAddress(String ipAddress);

    boolean existsByIpAddress(String ipAddress);

    boolean existsByIpAddressAndIdNot(String ipAddress, Long id);

    long countByStatus(DeviceStatus status);

    List<Device> findAllByOrderByNameAsc();

    List<Device> findByIpAddressIn(List<String> ipAddresses);
}
