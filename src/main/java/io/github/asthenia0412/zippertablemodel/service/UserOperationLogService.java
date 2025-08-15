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

/**
 * 用户操作日志服务类
 * 提供操作日志的记录、查询和回滚等功能
 */
@Service
public class UserOperationLogService {
    // 使用中文日志提示
    private static final Logger logger = LoggerFactory.getLogger(UserOperationLogService.class);
    private final UserOperationLogMapper logMapper;
    private final ObjectMapper objectMapper;

    @Autowired
    public UserOperationLogService(UserOperationLogMapper logMapper, ObjectMapper objectMapper) {
        this.logMapper = logMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 记录用户操作日志（核心方法）
     * 业务逻辑：
     * 1. 创建新的操作日志记录
     * 2. 将操作前后的状态转换为JSON存储
     * 3. 设置版本时间范围（当前时间到9999年）
     * 4. 将之前的日志标记为非当前版本
     * 5. 插入新日志记录
     *
     * @param userId 操作用户ID
     * @param operationType 操作类型（CREATE/UPDATE/DELETE等）
     * @param operationObject 操作对象类型（如USER/ORDER等）
     * @param objectId 被操作对象的ID
     * @param beforeState 操作前的对象状态（将被转为JSON存储）
     * @param afterState 操作后的对象状态（将被转为JSON存储）
     * @param createdBy 操作创建者
     */
    @Transactional
    public void recordOperation(String userId, String operationType, String operationObject,
                                String objectId, Object beforeState, Object afterState, String createdBy) {
        try {
            // 1. 创建日志对象并设置基本信息
            UserOperationLog log = new UserOperationLog();
            log.setUserId(userId);
            log.setOperationType(operationType);
            log.setOperationObject(operationObject);
            log.setObjectId(objectId);

            // 2. 序列化状态对象为JSON字符串
            log.setBeforeState(beforeState != null ? objectMapper.writeValueAsString(beforeState) : null);
            log.setAfterState(afterState != null ? objectMapper.writeValueAsString(afterState) : null);

            // 3. 设置版本时间范围（当前时间到"永久"）
            log.setVersionStart(LocalDateTime.now());
            log.setVersionEnd(LocalDateTime.of(9999, 12, 31, 23, 59, 59));
            log.setIsCurrent(true);
            log.setCreatedBy(createdBy);

            // 4. 更新之前的日志记录（标记为非当前版本）
            logMapper.updatePreviousLog(log);

            // 5. 插入新日志记录
            logMapper.insertLog(log);

            logger.info("记录操作日志成功 | 用户ID:{} | 操作类型:{} | 对象ID:{}", userId, operationType, objectId);
        } catch (Exception e) {
            logger.error("记录操作日志失败 | 错误信息:{}", e.getMessage());
            throw new RuntimeException("记录操作日志失败", e);
        }
    }

    /**
     * 获取对象的当前状态
     * 业务逻辑：查询指定对象最新的操作日志记录
     *
     * @param objectId 要查询的对象ID
     * @return 最新的操作日志记录
     */
    public UserOperationLog getCurrentState(String objectId) {
        return logMapper.findCurrentByObjectId(objectId);
    }

    /**
     * 查询指定时间范围内的操作历史
     * 业务逻辑：按时间范围过滤某个对象的操作记录
     *
     * @param objectId 要查询的对象ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 符合时间范围的日志列表
     */
    public List<UserOperationLog> getHistoryByTimeRange(String objectId, LocalDateTime startTime, LocalDateTime endTime) {
        return logMapper.findByTimeRange(objectId, startTime, endTime);
    }

    /**
     * 按用户和操作类型查询日志
     * 业务逻辑：组合条件查询特定用户的操作记录
     *
     * @param userId 用户ID
     * @param operationType 操作类型（可选）
     * @return 符合条件的日志列表
     */
    public List<UserOperationLog> getLogsByUserAndType(String userId, String operationType) {
        return logMapper.findByUserIdAndType(userId, operationType);
    }

    /**
     * 回滚到指定时间点的状态
     * 业务逻辑：
     * 1. 查找目标时间点的日志记录
     * 2. 记录一条新的ROLLBACK操作日志
     * 3. 将当前状态与目标状态作为前后状态对比
     *
     * @param objectId 要回滚的对象ID
     * @param targetTime 目标时间点
     * @param createdBy 操作执行者
     */
    @Transactional
    public void rollbackToTime(String objectId, LocalDateTime targetTime, String createdBy) {
        // 1. 查找目标时间点的日志记录
        List<UserOperationLog> logs = logMapper.findByTimeRange(objectId, targetTime, targetTime);
        if (logs.isEmpty()) {
            logger.warn("未找到可回滚的日志记录 | 对象ID:{} | 目标时间:{}", objectId, targetTime);
            return;
        }

        // 2. 获取目标日志记录
        UserOperationLog targetLog = logs.get(0);

        // 3. 记录回滚操作
        recordOperation(
                targetLog.getUserId(),
                "ROLLBACK",
                targetLog.getOperationObject(),
                objectId,
                getCurrentState(objectId).getAfterState(), // 当前状态作为操作前状态
                targetLog.getAfterState(),                 // 目标状态作为操作后状态
                createdBy
        );

        logger.info("状态回滚成功 | 对象ID:{} | 回滚到时间:{}", objectId, targetTime);
    }

    /**
     * 批量记录操作日志
     * 业务逻辑：高效批量插入多条操作日志记录
     *
     * @param logs 要记录的日志列表
     */
    @Transactional
    public void batchRecordOperations(List<UserOperationLog> logs) {
        logMapper.batchInsertLogs(logs);
        logger.info("批量记录操作日志成功 | 数量:{}条", logs.size());
    }
}