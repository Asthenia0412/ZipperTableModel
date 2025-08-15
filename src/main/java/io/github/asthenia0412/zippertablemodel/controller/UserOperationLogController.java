package io.github.asthenia0412.zippertablemodel.controller;

import io.github.asthenia0412.zippertablemodel.model.UserOperationLog;
import io.github.asthenia0412.zippertablemodel.service.UserOperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/operation-logs")
public class UserOperationLogController {

    private final UserOperationLogService logService;

    @Autowired
    public UserOperationLogController(UserOperationLogService logService) {
        this.logService = logService;
    }

    /**
     * 记录操作日志
     */
    @PostMapping
    public ResponseEntity<Void> recordOperation(
            @RequestParam String userId,
            @RequestParam String operationType,
            @RequestParam String operationObject,
            @RequestParam String objectId,
            @RequestBody(required = false) Object beforeState,
            @RequestBody(required = false) Object afterState,
            @RequestParam String createdBy) {

        logService.recordOperation(userId, operationType, operationObject,
                objectId, beforeState, afterState, createdBy);
        return ResponseEntity.ok().build();
    }

    /**
     * 批量记录操作日志
     */
    @PostMapping("/batch")
    public ResponseEntity<Void> batchRecordOperations(@RequestBody List<UserOperationLog> logs) {
        logService.batchRecordOperations(logs);
        return ResponseEntity.ok().build();
    }

    /**
     * 获取对象当前状态
     */
    @GetMapping("/current/{objectId}")
    public ResponseEntity<UserOperationLog> getCurrentState(@PathVariable String objectId) {
        return ResponseEntity.ok(logService.getCurrentState(objectId));
    }

    /**
     * 查询时间范围内的操作历史
     */
    @GetMapping("/history/{objectId}")
    public ResponseEntity<List<UserOperationLog>> getHistoryByTimeRange(
            @PathVariable String objectId,
            @RequestParam LocalDateTime startTime,
            @RequestParam LocalDateTime endTime) {

        return ResponseEntity.ok(logService.getHistoryByTimeRange(objectId, startTime, endTime));
    }

    /**
     * 按用户和操作类型查询日志
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<UserOperationLog>> getLogsByUserAndType(
            @PathVariable String userId,
            @RequestParam(required = false) String operationType) {

        return ResponseEntity.ok(logService.getLogsByUserAndType(userId, operationType));
    }

    /**
     * 回滚到指定时间点状态
     */
    @PostMapping("/rollback/{objectId}")
    public ResponseEntity<Void> rollbackToTime(
            @PathVariable String objectId,
            @RequestParam LocalDateTime targetTime,
            @RequestParam String createdBy) {

        logService.rollbackToTime(objectId, targetTime, createdBy);
        return ResponseEntity.ok().build();
    }

    /**
     * 异常处理示例
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleException(RuntimeException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}