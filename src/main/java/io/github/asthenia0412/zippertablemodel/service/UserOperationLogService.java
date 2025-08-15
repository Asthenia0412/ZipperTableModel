package io.github.asthenia0412.zippertablemodel.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.asthenia0412.zippertablemodel.mapper.UserOperationLogMapper;
import io.github.asthenia0412.zippertablemodel.model.UserOperationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserOperationLogService {
    private static final Logger logger = LoggerFactory.getLogger(UserOperationLogService.class);
    private final UserOperationLogMapper logMapper;
    private final ObjectMapper objectMapper;

    @Autowired
    public UserOperationLogService(UserOperationLogMapper logMapper, ObjectMapper objectMapper) {
        this.logMapper = logMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void recordOperation(String userId, String operationType, String operationObject, String objectId, Object beforeState, Object afterState, String createdBy) {
        try {
            UserOperationLog log = new UserOperationLog();
            log.setUserId(userId);
            log.setOperationType(operationType);
            log.setOperationObject(operationObject);
            log.setObjectId(objectId);
            log.setBeforeState(beforeState != null ? objectMapper.writeValueAsString(beforeState) : null);
            log.setAfterState(afterState != null ? objectMapper.writeValueAsString(afterState) : null);
            log.setVersionStart(LocalDateTime.now());
            log.setVersionEnd(LocalDateTime.of(9999, 12, 31, 23, 59, 59));
            log.setIsCurrent(true);
            log.setCreatedBy(createdBy);

            // Update previous log
            logMapper.updatePreviousLog(log);
            // Insert new log
            logMapper.insertLog(log);
            logger.info("Recorded operation log: userId={}, operationType={}, objectId={}", userId, operationType, objectId);
        } catch (Exception e) {
            logger.error("Failed to record operation log: {}", e.getMessage());
            throw new RuntimeException("Failed to record operation log", e);
        }
    }

    public UserOperationLog getCurrentState(String objectId) {
        return logMapper.findCurrentByObjectId(objectId);
    }

    public List<UserOperationLog> getHistoryByTimeRange(String objectId, LocalDateTime startTime, LocalDateTime endTime) {
        return logMapper.findByTimeRange(objectId, startTime, endTime);
    }

    public List<UserOperationLog> getLogsByUserAndType(String userId, String operationType) {
        return logMapper.findByUserIdAndType(userId, operationType);
    }

    @Transactional
    public void rollbackToTime(String objectId, LocalDateTime targetTime, String createdBy) {
        List<UserOperationLog> logs = logMapper.findByTimeRange(objectId, targetTime, targetTime);
        if (logs.isEmpty()) {
            logger.warn("No valid log found for objectId={} at time={}", objectId, targetTime);
            return;
        }
        UserOperationLog targetLog = logs.get(0);
        recordOperation(targetLog.getUserId(), "ROLLBACK", targetLog.getOperationObject(), objectId,
                getCurrentState(objectId).getAfterState(), targetLog.getAfterState(), createdBy);
        logger.info("Rolled back state for objectId={} to time={}", objectId, targetTime);
    }

    @Transactional
    public void batchRecordOperations(List<UserOperationLog> logs) {
        logMapper.batchInsertLogs(logs);
        logger.info("Batch recorded {} operation logs", logs.size());
    }
}