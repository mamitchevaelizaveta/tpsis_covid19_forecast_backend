package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.controller.model.NotificationSettingsDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import by.rnpcmt.forecasting.data.entity.NotificationData;
import by.rnpcmt.forecasting.data.entity.NotificationSettingsData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.ImportMetadataRepository;
import by.rnpcmt.forecasting.data.repository.NotificationRepository;
import by.rnpcmt.forecasting.data.repository.NotificationSettingsRepository;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationSettingsRepository settingsRepository;
    @Mock
    private ImportMetadataRepository importMetadataRepository;
    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private JavaMailSender mailSender;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationRepository, settingsRepository,
                importMetadataRepository, factDataRepository, mailSender, false, 7);
    }

    @Test
    void createNotificationStoresUnreadEntry() {
        service.createNotification("Title", "Message", NotificationData.NotificationType.SYSTEM);

        ArgumentCaptor<NotificationData> captor = ArgumentCaptor.forClass(NotificationData.class);
        verify(notificationRepository).save(captor.capture());
        NotificationData saved = captor.getValue();
        assertEquals("Title", saved.getTitle());
        assertEquals("Message", saved.getMessage());
        assertEquals(NotificationData.NotificationType.SYSTEM, saved.getType());
        assertFalse(saved.isRead());
        assertNotNull(saved.getCreatedAt());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void notifyHelpersUseExpectedTypes() {
        service.notifyDataLoaded("CSV");
        service.notifyForecastCompleted("ARIMA", "Minsk");
        service.notifyForecastError("SIR", "Minsk", "boom");

        ArgumentCaptor<NotificationData> captor = ArgumentCaptor.forClass(NotificationData.class);
        verify(notificationRepository, org.mockito.Mockito.times(3)).save(captor.capture());
        assertEquals(NotificationData.NotificationType.DATA_LOADED, captor.getAllValues().get(0).getType());
        assertEquals(NotificationData.NotificationType.FORECAST_COMPLETED, captor.getAllValues().get(1).getType());
        assertEquals(NotificationData.NotificationType.SYSTEM, captor.getAllValues().get(2).getType());
    }

    @Test
    void sendNotificationIgnoresBlankRecipient() {
        service.sendNotification(" ", "subject", "text");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendNotificationSwallowsMailErrors() {
        doThrow(new RuntimeException("smtp down")).when(mailSender)
                .send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> service.sendNotification("a@b.c", "subject", "text"));
    }

    @Test
    void createNotificationSendsEmailWhenEnabled() {
        NotificationService emailService = new NotificationService(notificationRepository,
                settingsRepository, importMetadataRepository, factDataRepository, mailSender, true, 7);
        NotificationSettingsData settings = new NotificationSettingsData();
        settings.setEmailEnabled(true);
        settings.setDataLoadedEnabled(true);
        settings.setRecipients("a@b.c;c@d.e");
        when(settingsRepository.findByEmailEnabledTrue()).thenReturn(List.of(settings));

        emailService.createNotification("Title", "Message",
                NotificationData.NotificationType.DATA_LOADED);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertEquals(2, captor.getValue().getTo().length);
    }

    @Test
    void getNotificationsRejectsUnknownType() {
        assertThrows(InvalidParametersException.class,
                () -> service.getNotifications("UNKNOWN", null));
    }

    @Test
    void getNotificationsAppliesTypeAndReadFilter() {
        when(notificationRepository.findByTypeAndIsReadOrderByCreatedAtDesc(
                NotificationData.NotificationType.SYSTEM, true)).thenReturn(List.of());

        assertTrue(service.getNotifications("system", true).isEmpty());
    }

    @Test
    void getNotificationsAppliesTypeFilter() {
        when(notificationRepository.findByTypeOrderByCreatedAtDesc(
                NotificationData.NotificationType.DATA_LOADED)).thenReturn(List.of());

        assertTrue(service.getNotifications("DATA_LOADED", null).isEmpty());
    }

    @Test
    void getNotificationsAppliesReadFilter() {
        when(notificationRepository.findByIsReadOrderByCreatedAtDesc(false)).thenReturn(List.of());

        assertTrue(service.getNotifications(null, false).isEmpty());
    }

    @Test
    void getNotificationsReturnsAllWithoutFilters() {
        NotificationData notification = new NotificationData();
        when(notificationRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(notification));

        assertEquals(List.of(notification), service.getNotifications(null, null));
    }

    @Test
    void markAsReadUpdatesEntry() {
        NotificationData notification = new NotificationData();
        notification.setId(1L);
        notification.setRead(false);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        service.markAsRead(1L);

        assertTrue(notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsReadThrowsWhenMissing() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.markAsRead(1L));
    }

    @Test
    void getSettingsReturnsStoredSettings() {
        NotificationSettingsData settings = new NotificationSettingsData();
        settings.setUserId(3L);
        when(settingsRepository.findByUserId(3L)).thenReturn(Optional.of(settings));

        assertEquals(settings, service.getSettings(3L));
    }

    @Test
    void getSettingsReturnsDefaultWhenMissing() {
        when(settingsRepository.findByUserId(3L)).thenReturn(Optional.empty());

        NotificationSettingsData settings = service.getSettings(3L);

        assertEquals(3L, settings.getUserId());
        assertEquals(7, settings.getStaleThresholdDays());
        assertNotNull(settings.getUpdatedAt());
        verify(settingsRepository, never()).save(any());
    }

    @Test
    void updateSettingsAppliesProvidedFields() {
        NotificationSettingsData settings = new NotificationSettingsData();
        settings.setUserId(3L);
        when(settingsRepository.findByUserId(3L)).thenReturn(Optional.of(settings));
        when(settingsRepository.save(settings)).thenReturn(settings);
        NotificationSettingsDto dto = new NotificationSettingsDto();
        dto.setEmailEnabled(true);
        dto.setRecipients("a@b.c");
        dto.setStaleThresholdDays(10);
        dto.setCheckPeriodMinutes(30);

        NotificationSettingsData result = service.updateSettings(3L, dto);

        assertTrue(result.isEmailEnabled());
        assertEquals("a@b.c", result.getRecipients());
        assertEquals(10, result.getStaleThresholdDays());
        assertEquals(30, result.getCheckPeriodMinutes());
        assertNotNull(result.getUpdatedAt());
    }

    @Test
    void updateSettingsRejectsInvalidStaleThreshold() {
        NotificationSettingsData settings = new NotificationSettingsData();
        when(settingsRepository.findByUserId(3L)).thenReturn(Optional.of(settings));
        NotificationSettingsDto dto = new NotificationSettingsDto();
        dto.setStaleThresholdDays(0);

        assertThrows(InvalidParametersException.class,
                () -> service.updateSettings(3L, dto));
    }

    @Test
    void updateSettingsRejectsInvalidCheckPeriod() {
        NotificationSettingsData settings = new NotificationSettingsData();
        when(settingsRepository.findByUserId(3L)).thenReturn(Optional.of(settings));
        NotificationSettingsDto dto = new NotificationSettingsDto();
        dto.setCheckPeriodMinutes(-1);

        assertThrows(InvalidParametersException.class,
                () -> service.updateSettings(3L, dto));
    }

    @Test
    void checkForNewDataDoesNothingWithoutImports() {
        when(importMetadataRepository.findFirstByOrderByImportedAtDesc())
                .thenReturn(Optional.empty());

        service.checkForNewData();

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void checkForNewDataNotifiesAboutFreshImport() {
        ImportMetadataData metadata = new ImportMetadataData();
        metadata.setSourceType("CSV");
        metadata.setImportedAt(LocalDateTime.now());
        NotificationData last = new NotificationData();
        last.setCreatedAt(LocalDateTime.now().minusDays(1));
        when(importMetadataRepository.findFirstByOrderByImportedAtDesc())
                .thenReturn(Optional.of(metadata));
        when(notificationRepository.findFirstByTypeOrderByCreatedAtDesc(
                NotificationData.NotificationType.DATA_LOADED)).thenReturn(Optional.of(last));

        service.checkForNewData();

        ArgumentCaptor<NotificationData> captor = ArgumentCaptor.forClass(NotificationData.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(NotificationData.NotificationType.DATA_LOADED, captor.getValue().getType());
    }

    @Test
    void checkForNewDataSkipsOlderImport() {
        ImportMetadataData metadata = new ImportMetadataData();
        metadata.setSourceType("CSV");
        metadata.setImportedAt(LocalDateTime.now().minusDays(2));
        NotificationData last = new NotificationData();
        last.setCreatedAt(LocalDateTime.now().minusDays(1));
        when(importMetadataRepository.findFirstByOrderByImportedAtDesc())
                .thenReturn(Optional.of(metadata));
        when(notificationRepository.findFirstByTypeOrderByCreatedAtDesc(
                NotificationData.NotificationType.DATA_LOADED)).thenReturn(Optional.of(last));

        service.checkForNewData();

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void checkForStaleDataDoesNothingWithoutFacts() {
        when(factDataRepository.findFirstByOrderByDateDesc()).thenReturn(Optional.empty());

        service.checkForStaleData();

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void checkForStaleDataIgnoresRecentData() {
        FactData fact = new FactData();
        fact.setDate(LocalDate.now().minusDays(1));
        when(factDataRepository.findFirstByOrderByDateDesc()).thenReturn(Optional.of(fact));

        service.checkForStaleData();

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void checkForStaleDataCreatesSystemNotification() {
        FactData fact = new FactData();
        fact.setDate(LocalDate.now().minusDays(10));
        when(factDataRepository.findFirstByOrderByDateDesc()).thenReturn(Optional.of(fact));
        when(notificationRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        service.checkForStaleData();

        ArgumentCaptor<NotificationData> captor = ArgumentCaptor.forClass(NotificationData.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(NotificationData.NotificationType.SYSTEM, captor.getValue().getType());
    }
}
