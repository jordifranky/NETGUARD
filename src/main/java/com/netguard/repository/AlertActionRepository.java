package com.netguard.repository;

import com.netguard.model.ActionType;
import com.netguard.model.AlertAction;
import com.netguard.model.Device;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertActionRepository extends JpaRepository<AlertAction, Long> {

    @EntityGraph(attributePaths = {"alert", "device", "performedBy"})
    List<AlertAction> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"alert", "device", "performedBy"})
    List<AlertAction> findByActionTypeOrderByCreatedAtDescIdDesc(ActionType actionType);

    @EntityGraph(attributePaths = {"alert", "device", "performedBy"})
    List<AlertAction> findByAlertIdOrderByCreatedAtDescIdDesc(Long alertId);

    // Aislamiento simulado
    Optional<AlertAction> findFirstByDeviceAndActionTypeInOrderByCreatedAtDescIdDesc(
            Device device, List<ActionType> types);

    @EntityGraph(attributePaths = {"device"})
    List<AlertAction> findByDeviceIdInAndActionTypeInOrderByCreatedAtDescIdDesc(
            List<Long> deviceIds, List<ActionType> types);
}
