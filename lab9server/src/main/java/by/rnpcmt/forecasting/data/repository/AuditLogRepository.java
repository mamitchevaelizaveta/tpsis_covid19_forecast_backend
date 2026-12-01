package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.AuditLogData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogData, Long> {
    List<AuditLogData> findAllByOrderByCreatedAtDesc();

    List<AuditLogData> findByActorLoginOrderByCreatedAtDesc(String actorLogin);

    List<AuditLogData> findByActionOrderByCreatedAtDesc(String action);
}
