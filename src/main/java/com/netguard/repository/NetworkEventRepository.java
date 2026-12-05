package com.netguard.repository;

import com.netguard.dto.EventTimePoint;
import com.netguard.model.EventSource;
import com.netguard.model.NetworkEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface NetworkEventRepository extends JpaRepository<NetworkEvent, Long>, JpaSpecificationExecutor<NetworkEvent> {

    boolean existsByFingerprint(String fingerprint);

    long countBySource(EventSource source);

    List<NetworkEvent> findTop8ByOrderByEventTimeDescIdDesc();

    long countBySrcIpAndEventTimeBetween(String srcIp, Instant from, Instant to);

    @Query("""
            select count(distinct e.destPort) from NetworkEvent e
            where e.srcIp = :srcIp and e.destPort is not null
              and e.eventTime between :from and :to
            """)
    long countDistinctDestPorts(@Param("srcIp") String srcIp,
                                @Param("from") Instant from,
                                @Param("to") Instant to);

    @Query("select new com.netguard.dto.EventTimePoint(e.source, e.eventTime) "
            + "from NetworkEvent e where e.eventTime >= :since")
    List<EventTimePoint> findTimePointsSince(@Param("since") Instant since);

    @Query("select e.eventType, count(e) from NetworkEvent e group by e.eventType order by count(e) desc")
    List<Object[]> countGroupedByEventType();

    @Query("select distinct e.eventType from NetworkEvent e order by e.eventType asc")
    List<String> findDistinctEventTypes();
}
