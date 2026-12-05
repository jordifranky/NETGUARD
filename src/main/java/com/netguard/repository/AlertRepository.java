package com.netguard.repository;

import com.netguard.dto.AlertTimePoint;
import com.netguard.model.Alert;
import com.netguard.model.AlertStatus;
import com.netguard.model.DetectionRule;
import com.netguard.model.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

import java.time.Instant;
import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long>, JpaSpecificationExecutor<Alert> {

    @Override
    @EntityGraph(attributePaths = {"rule", "event"})
    Page<Alert> findAll(@Nullable Specification<Alert> spec, Pageable pageable);

    long countByStatus(AlertStatus status);

    long countByStatusIn(List<AlertStatus> statuses);

    long countBySeverity(Severity severity);

    @EntityGraph(attributePaths = {"rule", "event"})
    List<Alert> findTop8ByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"rule", "event"})
    List<Alert> findTop5ByStatusOrderByCreatedAtDescIdDesc(AlertStatus status);

    List<Alert> findByEventIdOrderByIdAsc(Long eventId);

    @Query("select a.severity, count(a) from Alert a group by a.severity")
    List<Object[]> countGroupedBySeverity();

    @Query("select new com.netguard.dto.AlertTimePoint(a.severity, a.createdAt) "
            + "from Alert a where a.createdAt >= :since")
    List<AlertTimePoint> findTimePointsSince(@Param("since") Instant since);

    // Evita alertas duplicadas en ventana
    @Query("""
            select count(a) > 0 from Alert a
            where a.rule = :rule and a.event.srcIp = :srcIp
              and a.event.eventTime between :from and :to
            """)
    boolean existsForRuleAndSource(@Param("rule") DetectionRule rule,
                                   @Param("srcIp") String srcIp,
                                   @Param("from") Instant from,
                                   @Param("to") Instant to);
}
