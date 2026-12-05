package com.netguard.service;

import com.netguard.exception.NotFoundException;
import com.netguard.model.EventSource;
import com.netguard.model.NetworkEvent;
import com.netguard.model.Severity;
import com.netguard.repository.NetworkEventRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class EventQueryService {

    private final NetworkEventRepository events;

    public EventQueryService(NetworkEventRepository events) {
        this.events = events;
    }

    public Page<NetworkEvent> search(EventSource source, String srcIp, int page, int size) {
        return search(source, srcIp, null, null, null, page, size);
    }

    public Page<NetworkEvent> search(EventSource source, String srcIp, String eventType,
                                     Severity severity, String query, int page, int size) {
        Specification<NetworkEvent> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (source != null) {
                predicates.add(cb.equal(root.get("source"), source));
            }
            if (srcIp != null && !srcIp.isBlank()) {
                predicates.add(cb.equal(root.get("srcIp"), srcIp.trim()));
            }
            if (eventType != null && !eventType.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("eventType")), eventType.trim().toLowerCase(Locale.ROOT)));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("srcIp")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("destIp"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("signature"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("protocol"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return events.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "eventTime", "id")));
    }

    public List<String> distinctEventTypes() {
        return events.findDistinctEventTypes();
    }

    public NetworkEvent get(Long id) {
        return events.findById(id).orElseThrow(() -> new NotFoundException("El evento " + id + " no existe."));
    }
}
