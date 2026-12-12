package hr.backend.domain;

import java.time.OffsetDateTime;

public class Application {
    public Long applicationId;
    public Long vacancyId;
    public Long candidateId;
    public String status;
    public OffsetDateTime createdAt;
    public OffsetDateTime updatedAt;
}