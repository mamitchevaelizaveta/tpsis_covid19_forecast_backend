package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.AuditLogData;
import by.rnpcmt.forecasting.data.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditService service;

    @BeforeEach
    void setUp() {
        service = new AuditService(auditLogRepository);
    }

    @Test
    void logPersistsEntryWithTimestamps() {
        service.log(1L, "admin", "USER_CREATE", "User", 5L, "created");

        ArgumentCaptor<AuditLogData> captor = ArgumentCaptor.forClass(AuditLogData.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLogData entry = captor.getValue();
        assertEquals(1L, entry.getActorId());
        assertEquals("admin", entry.getActorLogin());
        assertEquals("USER_CREATE", entry.getAction());
        assertEquals("User", entry.getEntityType());
        assertEquals(5L, entry.getEntityId());
        assertEquals("created", entry.getDetails());
        assertNotNull(entry.getCreatedAt());
    }

    @Test
    void findFiltersByActorFirst() {
        AuditLogData entry = new AuditLogData();
        when(auditLogRepository.findByActorLoginOrderByCreatedAtDesc("admin"))
                .thenReturn(List.of(entry));

        assertEquals(List.of(entry), service.find("admin", "USER_CREATE"));
    }

    @Test
    void findFiltersByActionWhenActorIsBlank() {
        AuditLogData entry = new AuditLogData();
        when(auditLogRepository.findByActionOrderByCreatedAtDesc("USER_CREATE"))
                .thenReturn(List.of(entry));

        assertEquals(List.of(entry), service.find(" ", "USER_CREATE"));
    }

    @Test
    void findReturnsAllWhenNoFilters() {
        AuditLogData entry = new AuditLogData();
        when(auditLogRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(entry));

        assertEquals(List.of(entry), service.find(null, null));
    }
}
