package com.netguard.service;

import com.netguard.dto.DeviceForm;
import com.netguard.exception.BusinessException;
import com.netguard.exception.NotFoundException;
import com.netguard.model.Device;
import com.netguard.model.DeviceStatus;
import com.netguard.model.DeviceType;
import com.netguard.repository.DeviceRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class DeviceService {

    private static final Logger log = LoggerFactory.getLogger(DeviceService.class);

    private final DeviceRepository devices;

    public DeviceService(DeviceRepository devices) {
        this.devices = devices;
    }

    @Transactional(readOnly = true)
    public List<Device> list() {
        return devices.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Device> search(String query, DeviceType type, DeviceStatus status) {
        if ((query == null || query.isBlank()) && type == null && status == null) {
            return list();
        }
        Specification<Device> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("ipAddress")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("macAddress"), "")), pattern)
                ));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("deviceType"), type));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return devices.findAll(spec, Sort.by(Sort.Direction.ASC, "name"));
    }

    @Transactional(readOnly = true)
    public List<Device> findByIps(List<String> ips) {
        if (ips == null || ips.isEmpty()) {
            return List.of();
        }
        return devices.findByIpAddressIn(ips);
    }

    @Transactional(readOnly = true)
    public Device get(Long id) {
        return devices.findById(id).orElseThrow(() -> new NotFoundException("El dispositivo " + id + " no existe."));
    }

    @Transactional
    public Device create(DeviceForm form) {
        String ip = form.getIpAddress().trim();
        if (devices.existsByIpAddress(ip)) {
            throw new BusinessException("Ya existe un dispositivo registrado con la IP " + ip + ".");
        }
        Device device = new Device();
        apply(device, form);
        Device saved = devices.save(device);
        log.info("Dispositivo registrado: {} ({})", saved.getName(), saved.getIpAddress());
        return saved;
    }

    @Transactional
    public Device update(Long id, DeviceForm form) {
        Device device = get(id);
        String ip = form.getIpAddress().trim();
        if (devices.existsByIpAddressAndIdNot(ip, id)) {
            throw new BusinessException("Ya existe otro dispositivo con la IP " + ip + ".");
        }
        apply(device, form);
        log.info("Dispositivo actualizado: {} ({})", device.getName(), device.getIpAddress());
        return devices.save(device);
    }

    @Transactional
    public Device toggleStatus(Long id) {
        Device device = get(id);
        device.setStatus(device.isActive() ? DeviceStatus.INACTIVE : DeviceStatus.ACTIVE);
        log.info("Dispositivo {} ahora {}", device.getIpAddress(), device.getStatus());
        return devices.save(device);
    }

    public DeviceForm toForm(Device device) {
        DeviceForm form = new DeviceForm();
        form.setName(device.getName());
        form.setIpAddress(device.getIpAddress());
        form.setMacAddress(device.getMacAddress());
        form.setDeviceType(device.getDeviceType());
        return form;
    }

    private void apply(Device device, DeviceForm form) {
        device.setName(form.getName().trim());
        device.setIpAddress(form.getIpAddress().trim());
        String mac = form.getMacAddress();
        device.setMacAddress(mac == null || mac.isBlank() ? null : mac.trim().toUpperCase(Locale.ROOT).replace('-', ':'));
        device.setDeviceType(form.getDeviceType());
    }
}
