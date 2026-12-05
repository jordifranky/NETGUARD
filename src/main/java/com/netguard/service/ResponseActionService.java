package com.netguard.service;

import com.netguard.exception.BusinessException;
import com.netguard.model.ActionType;
import com.netguard.model.AlertAction;
import com.netguard.model.Device;
import com.netguard.repository.AlertActionRepository;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Respuesta simulada
@Service
public class ResponseActionService {

    private static final Logger log = LoggerFactory.getLogger(ResponseActionService.class);
    private static final List<ActionType> ISOLATION_TYPES = List.of(ActionType.ISOLATION_REQUEST, ActionType.RELEASE);

    private final AlertActionRepository actions;
    private final AlertRepository alerts;
    private final UserRepository users;
    private final DeviceService deviceService;

    public ResponseActionService(AlertActionRepository actions, AlertRepository alerts,
                                 UserRepository users, DeviceService deviceService) {
        this.actions = actions;
        this.alerts = alerts;
        this.users = users;
        this.deviceService = deviceService;
    }

    @Transactional
    public AlertAction requestIsolation(Long deviceId, Long alertId, String reason, String username) {
        Device device = deviceService.get(deviceId);
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Debe indicar el motivo del aislamiento.");
        }
        if (isIsolated(device)) {
            throw new BusinessException("El dispositivo " + device.getName() + " ya tiene un aislamiento activo.");
        }
        AlertAction action = build(ActionType.ISOLATION_REQUEST, device, alertId, reason.trim(), username);
        log.info("Aislamiento SIMULADO solicitado para {} por {}", device.getIpAddress(), username);
        return actions.save(action);
    }

    @Transactional
    public AlertAction release(Long deviceId, String reason, String username) {
        return release(deviceId, null, reason, username);
    }

    @Transactional
    public AlertAction release(Long deviceId, Long alertId, String reason, String username) {
        Device device = deviceService.get(deviceId);
        if (!isIsolated(device)) {
            throw new BusinessException("El dispositivo " + device.getName() + " no está aislado.");
        }
        String text = reason == null || reason.isBlank() ? "Liberación solicitada por el usuario" : reason.trim();
        AlertAction action = build(ActionType.RELEASE, device, alertId, text, username);
        log.info("Liberación SIMULADA de {} por {}", device.getIpAddress(), username);
        return actions.save(action);
    }

    @Transactional(readOnly = true)
    public boolean isIsolated(Device device) {
        return actions.findFirstByDeviceAndActionTypeInOrderByCreatedAtDescIdDesc(device, ISOLATION_TYPES)
                .map(a -> a.getActionType() == ActionType.ISOLATION_REQUEST)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public Map<Long, Boolean> isolationStatus(List<Device> devices) {
        Map<Long, Boolean> map = new HashMap<>();
        if (devices == null || devices.isEmpty()) {
            return map;
        }
        List<Long> ids = devices.stream().map(Device::getId).toList();
        ids.forEach(id -> map.put(id, false));

        Map<Long, Boolean> resolved = new HashMap<>();
        for (AlertAction action : actions.findByDeviceIdInAndActionTypeInOrderByCreatedAtDescIdDesc(ids, ISOLATION_TYPES)) {
            Long devId = action.getDevice().getId();
            if (!resolved.containsKey(devId)) {
                boolean isolated = action.getActionType() == ActionType.ISOLATION_REQUEST;
                resolved.put(devId, isolated);
                map.put(devId, isolated);
            }
        }
        return map;
    }

    @Transactional(readOnly = true)
    public List<AlertAction> history() {
        return actions.findAllByOrderByCreatedAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public List<AlertAction> history(ActionType type) {
        return type == null ? history() : actions.findByActionTypeOrderByCreatedAtDescIdDesc(type);
    }

    @Transactional(readOnly = true)
    public List<AlertAction> historyForAlert(Long alertId) {
        return actions.findByAlertIdOrderByCreatedAtDescIdDesc(alertId);
    }

    private AlertAction build(ActionType type, Device device, Long alertId, String reason, String username) {
        AlertAction action = new AlertAction();
        action.setActionType(type);
        action.setDevice(device);
        action.setReason(reason.length() > 500 ? reason.substring(0, 500) : reason);
        action.setSimulated(true);
        action.setPerformedBy(users.findByUsername(username).orElse(null));
        if (alertId != null) {
            action.setAlert(alerts.findById(alertId)
                    .orElseThrow(() -> new BusinessException("La alerta indicada no existe.")));
        }
        return action;
    }
}
