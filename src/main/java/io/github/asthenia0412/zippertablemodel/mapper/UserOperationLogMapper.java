package io.github.asthenia0412.zippertablemodel.mapper;

import io.github.asthenia0412.zippertablemodel.model.UserOperationLog;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UserOperationLogMapper {
    void insertLog(UserOperationLog log);
    void updatePreviousLog(UserOperationLog log);
    UserOperationLog findCurrentByObjectId(String objectId);
    List<UserOperationLog> findByTimeRange(String objectId, LocalDateTime startTime, LocalDateTime endTime);
    List<UserOperationLog> findByUserIdAndType(String userId, String operationType);
    void batchInsertLogs(List<UserOperationLog> logs);
}
