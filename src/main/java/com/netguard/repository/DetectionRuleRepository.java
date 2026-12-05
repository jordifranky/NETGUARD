package com.netguard.repository;

import com.netguard.model.DetectionRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DetectionRuleRepository extends JpaRepository<DetectionRule, Long> {

    Optional<DetectionRule> findByCode(String code);

    List<DetectionRule> findAllByOrderByIdAsc();
}