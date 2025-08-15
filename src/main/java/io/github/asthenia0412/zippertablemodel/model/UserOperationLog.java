package io.github.asthenia0412.zippertablemodel.model;


import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserOperationLog {
    private Long logId;
    private String userId;
    private String operationType; // CREATE, UPDATE, DELETE
    private String operationObject; // USER, ROLE, PERMISSION
    private String objectId;
    private String beforeState; // JSON string
    private String afterState; // JSON string
    private LocalDateTime versionStart;
    private LocalDateTime versionEnd;
    private Boolean isCurrent;
    private String createdBy;
    private LocalDateTime createdAt;
}
