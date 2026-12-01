package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.AuditLogData;
import by.rnpcmt.forecasting.data.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(Long actorId, String actorLogin, String action,
                    String entityType, Long entityId, String details) {
        AuditLogData entry = new AuditLogData();
        entry.setActorId(actorId);
        entry.setActorLogin(actorLogin);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLogData> find(String actorLogin, String action) {
        if (actorLogin != null && !actorLogin.isBlank()) {
            return auditLogRepository.findByActorLoginOrderByCreatedAtDesc(actorLogin);
        }
        if (action != null && !action.isBlank()) {
            return auditLogRepository.findByActionOrderByCreatedAtDesc(action);
        }
        return auditLogRepository.findAllByOrderByCreatedAtDesc();
    }
}
