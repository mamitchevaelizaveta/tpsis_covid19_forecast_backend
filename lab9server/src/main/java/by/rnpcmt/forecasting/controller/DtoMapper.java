package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.model.AuditLogDto;
import by.rnpcmt.forecasting.controller.model.ImportMetadataDto;
import by.rnpcmt.forecasting.controller.model.NotificationDto;
import by.rnpcmt.forecasting.controller.model.UserDto;
import by.rnpcmt.forecasting.data.entity.AuditLogData;
import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import by.rnpcmt.forecasting.data.entity.NotificationData;
import by.rnpcmt.forecasting.data.entity.UserData;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserDto toUserDto(UserData user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setLogin(user.getLogin());
        dto.setEmail(user.getEmail());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPatronymic(user.getPatronymic());
        dto.setRole(UserDto.RoleEnum.fromValue(user.getRole()));
        dto.setStatus(UserDto.StatusEnum.fromValue(user.getStatus()));
        return dto;
    }

    public static AuditLogDto toAuditLogDto(AuditLogData entry) {
        AuditLogDto dto = new AuditLogDto();
        dto.setId(entry.getId());
        dto.setActorLogin(entry.getActorLogin());
        dto.setAction(entry.getAction());
        dto.setEntityType(entry.getEntityType());
        dto.setEntityId(entry.getEntityId());
        dto.setDetails(entry.getDetails());
        dto.setCreatedAt(entry.getCreatedAt());
        return dto;
    }

    public static ImportMetadataDto toImportMetadataDto(ImportMetadataData metadata) {
        ImportMetadataDto dto = new ImportMetadataDto();
        dto.setId(metadata.getId());
        dto.setSourceType(metadata.getSourceType());
        dto.setFileName(metadata.getFileName());
        dto.setImportedAt(metadata.getImportedAt());
        dto.setRecordsCount(metadata.getRecordsCount());
        dto.setStatus(ImportMetadataDto.StatusEnum.fromValue(metadata.getStatus()));
        dto.setErrorMessage(metadata.getErrorMessage());
        return dto;
    }

    public static NotificationDto toNotificationDto(NotificationData notification) {
        NotificationDto dto = new NotificationDto();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setType(NotificationDto.TypeEnum.fromValue(notification.getType().name()));
        dto.setIsRead(notification.isRead());
        dto.setCreatedAt(notification.getCreatedAt());
        return dto;
    }
}
