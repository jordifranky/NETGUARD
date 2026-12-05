package com.netguard.service;

import com.netguard.config.ViewFormatter;
import com.netguard.dto.AlertTimePoint;
import com.netguard.dto.ChartData;
import com.netguard.dto.DashboardStats;
import com.netguard.dto.EventTimePoint;
import com.netguard.dto.IncidentChartData;
import com.netguard.model.Alert;
import com.netguard.model.AlertStatus;
import com.netguard.model.DeviceStatus;
import com.netguard.model.EventSource;
import com.netguard.model.NetworkEvent;
import com.netguard.model.Severity;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.DeviceRepository;
import com.netguard.repository.NetworkEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final DeviceRepository devices;
    private final NetworkEventRepository events;
    private final AlertRepository alerts;
    private final ZoneId zone;

    public DashboardService(DeviceRepository devices, NetworkEventRepository events,
                            AlertRepository alerts, ViewFormatter formatter) {
        this.devices = devices;
        this.events = events;
        this.alerts = alerts;
        this.zone = formatter.zone();
    }

    public DashboardStats stats() {
        Map<String, Long> bySeverity = new LinkedHashMap<>();
        for (Severity s : Severity.values()) {
            bySeverity.put(s.name(), 0L);
        }
        for (Object[] row : alerts.countGroupedBySeverity()) {
            bySeverity.put(((Severity) row[0]).name(), (Long) row[1]);
        }
        Map<String, Long> byEventType = new LinkedHashMap<>();
        for (Object[] row : events.countGroupedByEventType()) {
            byEventType.put(String.valueOf(row[0]), (Long) row[1]);
        }
        long totalAlerts = alerts.count();
        long newAlerts = alerts.countByStatus(AlertStatus.NEW);
        long pendingAlerts = alerts.countByStatusIn(List.of(AlertStatus.NEW, AlertStatus.IN_REVIEW));
        return new DashboardStats(
                devices.count(),
                devices.countByStatus(DeviceStatus.ACTIVE),
                events.count(),
                events.countBySource(EventSource.SURICATA),
                events.countBySource(EventSource.SIMULATED),
                totalAlerts,
                newAlerts,
                pendingAlerts,
                alerts.countBySeverity(Severity.CRITICAL),
                alerts.countByStatus(AlertStatus.RESOLVED),
                bySeverity,
                byEventType);
    }

    public List<NetworkEvent> latestEvents() {
        return events.findTop8ByOrderByEventTimeDescIdDesc();
    }

    public List<Alert> latestAlerts() {
        return alerts.findTop8ByOrderByCreatedAtDescIdDesc();
    }

    // 1 = por hora (24h), >1 = por dia
    public ChartData eventsByPeriod(int days) {
        PeriodSpec spec = PeriodSpec.of(days, zone);
        long[] suricata = new long[spec.buckets];
        long[] simulated = new long[spec.buckets];
        for (EventTimePoint p : events.findTimePointsSince(spec.start.toInstant())) {
            int index = spec.bucketIndex(p.eventTime());
            if (index >= 0) {
                if (p.source() == EventSource.SURICATA) {
                    suricata[index]++;
                } else {
                    simulated[index]++;
                }
            }
        }
        return new ChartData(spec.labels, toList(suricata), toList(simulated));
    }

    public IncidentChartData incidentsByPeriod(int days) {
        PeriodSpec spec = PeriodSpec.of(days, zone);
        long[] total = new long[spec.buckets];
        long[] criticalHigh = new long[spec.buckets];
        for (AlertTimePoint p : alerts.findTimePointsSince(spec.start.toInstant())) {
            int index = spec.bucketIndex(p.createdAt());
            if (index >= 0) {
                total[index]++;
                if (p.severity() == Severity.CRITICAL || p.severity() == Severity.HIGH) {
                    criticalHigh[index]++;
                }
            }
        }
        return new IncidentChartData(spec.labels, toList(total), toList(criticalHigh));
    }

    private List<Long> toList(long[] values) {
        List<Long> list = new ArrayList<>(values.length);
        for (long v : values) {
            list.add(v);
        }
        return list;
    }

    private record PeriodSpec(ZoneId zone, ChronoUnit unit, int buckets, ZonedDateTime start, List<String> labels) {

        static PeriodSpec of(int days, ZoneId zone) {
            int period = days <= 1 ? 1 : Math.min(days, 90);
            boolean hourly = period == 1;
            ChronoUnit unit = hourly ? ChronoUnit.HOURS : ChronoUnit.DAYS;
            int buckets = hourly ? 24 : period;
            DateTimeFormatter labelFormat = DateTimeFormatter.ofPattern(hourly ? "HH:00" : "dd/MM");
            ZonedDateTime end = ZonedDateTime.now(zone).truncatedTo(unit);
            ZonedDateTime start = end.minus(buckets - 1L, unit);
            List<String> labels = new ArrayList<>(buckets);
            for (int i = 0; i < buckets; i++) {
                labels.add(labelFormat.format(start.plus(i, unit)));
            }
            return new PeriodSpec(zone, unit, buckets, start, labels);
        }

        int bucketIndex(java.time.Instant instant) {
            ZonedDateTime t = instant.atZone(zone).truncatedTo(unit);
            long index = unit.between(start, t);
            return (index >= 0 && index < buckets) ? (int) index : -1;
        }
    }
}
