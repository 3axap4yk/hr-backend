package hr.backend.domain;
import java.time.OffsetDateTime;
/** Данные события для истории; время и сохранение записи обеспечивает вызывающий слой. */
public record ApplicationHistory(Long applicationId, ApplicationStatus fromStatus,
        ApplicationStatus toStatus, Role changedByRole, String rejectionReason,
        OffsetDateTime changedAt) {}
