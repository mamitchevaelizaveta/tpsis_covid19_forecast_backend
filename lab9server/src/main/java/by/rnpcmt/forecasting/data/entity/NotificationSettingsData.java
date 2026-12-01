package by.rnpcmt.forecasting.data.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification_settings")
public class NotificationSettingsData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "data_loaded_enabled", nullable = false)
    private boolean dataLoadedEnabled = true;

    @Column(name = "data_stale_enabled", nullable = false)
    private boolean dataStaleEnabled = true;

    @Column(name = "forecast_completed_enabled", nullable = false)
    private boolean forecastCompletedEnabled = true;

    @Column(name = "forecast_error_enabled", nullable = false)
    private boolean forecastErrorEnabled = true;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = false;

    private String recipients;

    @Column(name = "stale_threshold_days", nullable = false)
    private Integer staleThresholdDays = 7;

    @Column(name = "check_period_minutes", nullable = false)
    private Integer checkPeriodMinutes = 60;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public boolean isDataLoadedEnabled() {
        return dataLoadedEnabled;
    }

    public void setDataLoadedEnabled(boolean dataLoadedEnabled) {
        this.dataLoadedEnabled = dataLoadedEnabled;
    }

    public boolean isDataStaleEnabled() {
        return dataStaleEnabled;
    }

    public void setDataStaleEnabled(boolean dataStaleEnabled) {
        this.dataStaleEnabled = dataStaleEnabled;
    }

    public boolean isForecastCompletedEnabled() {
        return forecastCompletedEnabled;
    }

    public void setForecastCompletedEnabled(boolean forecastCompletedEnabled) {
        this.forecastCompletedEnabled = forecastCompletedEnabled;
    }

    public boolean isForecastErrorEnabled() {
        return forecastErrorEnabled;
    }

    public void setForecastErrorEnabled(boolean forecastErrorEnabled) {
        this.forecastErrorEnabled = forecastErrorEnabled;
    }

    public boolean isInAppEnabled() {
        return inAppEnabled;
    }

    public void setInAppEnabled(boolean inAppEnabled) {
        this.inAppEnabled = inAppEnabled;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public void setEmailEnabled(boolean emailEnabled) {
        this.emailEnabled = emailEnabled;
    }

    public String getRecipients() {
        return recipients;
    }

    public void setRecipients(String recipients) {
        this.recipients = recipients;
    }

    public Integer getStaleThresholdDays() {
        return staleThresholdDays;
    }

    public void setStaleThresholdDays(Integer staleThresholdDays) {
        this.staleThresholdDays = staleThresholdDays;
    }

    public Integer getCheckPeriodMinutes() {
        return checkPeriodMinutes;
    }

    public void setCheckPeriodMinutes(Integer checkPeriodMinutes) {
        this.checkPeriodMinutes = checkPeriodMinutes;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
