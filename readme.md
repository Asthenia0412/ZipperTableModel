# 基于拉链表的日志审计解决方案

## 项目背景

操作日志必须具备：

- 完整性：记录所有用户操作
- 可追溯性：支持按时间点查询历史状态
- 不可篡改性：确保日志数据不被修改
- 可回滚性：支持恢复到任一历史状态

## 核心特性

### 拉链表实现

采用`version_start`和`version_end`时间戳标记记录有效期：

- `version_start`：记录生效时间
- `version_end`：记录失效时间（默认9999-12-31 23:59:59）
- `is_current`：标识当前有效记录

### 主要功能

1. **完整操作记录**
   - 记录用户ID、操作类型、操作对象等基本信息
   - 保存操作前后的完整状态（JSON格式）
2. **历史状态查询**
   - 支持按时间范围查询历史记录
   - 支持按用户和操作类型组合查询
3. **状态回滚**
   - 可回滚到任意时间点的状态
   - 回滚操作本身也会被记录
4. **批量处理**
   - 支持批量插入日志记录
   - 优化高并发场景下的写入性能

## 技术架构

### 后端技术栈

- **Spring Boot 2.6.13**：基础框架
- **MyBatis 3.5.9**：数据访问层
- **MySQL 8.0**：数据存储
- **Lombok**：简化代码

### 数据库设计

```sql
CREATE TABLE user_operation_log (
    log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(50) NOT NULL,
    operation_type VARCHAR(20) NOT NULL, -- CREATE, UPDATE, DELETE
    operation_object VARCHAR(50) NOT NULL, -- 如USER, ROLE等
    object_id VARCHAR(50) NOT NULL,
    before_state TEXT, -- 操作前状态(JSON)
    after_state TEXT, -- 操作后状态(JSON)
    version_start TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version_end TIMESTAMP NOT NULL DEFAULT '9999-12-31 23:59:59',
    is_current BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

## 快速开始

### 环境要求

- JDK 1.8+
- MySQL 8.0+
- Maven 3.6+

### 部署步骤

1. 创建数据库：

```sql
CREATE DATABASE audit_log;
USE audit_log;
-- 执行上述建表语句
```

1. 配置数据库连接：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/audit_log
    username: your_username
    password: your_password
```

1. 启动应用：

```cmd
mvn spring-boot:run
```

## 使用示例

### 记录操作日志

```java
// 示例：记录用户角色变更
logService.recordOperation(
    "user123", 
    "UPDATE", 
    "ROLE", 
    "role456", 
    "{\"role\":\"USER\"}", 
    "{\"role\":\"ADMIN\"}", 
    "admin"
);
```

### 查询当前状态

```java
UserOperationLog current = logService.getCurrentState("role456");
```

### 历史记录查询

```java
List<UserOperationLog> history = logService.getHistoryByTimeRange(
    "role456", 
    LocalDateTime.now().minusDays(7), 
    LocalDateTime.now()
);
```

### 状态回滚

```java
logService.rollbackToTime(
    "role456", 
    LocalDateTime.of(2023, 1, 1, 12, 0), 
    "admin"
);
```

## 性能优化

1. **索引优化**：
   - 为常用查询字段添加索引
   - 包括user_id、operation_type、version_start等
2. **批量处理**：
   - 支持批量插入日志记录
   - 大幅提升写入性能
3. **查询优化**：
   - 使用is_current字段优化当前状态查询
   - 分页查询避免大数据量传输

## 合规性说明

本系统完全满足标准要求：

1. **完整性**：记录所有关键操作及完整状态
2. **可追溯性**：支持精确到秒的历史记录查询
3. **不可篡改**：采用事务保证数据一致性
4. **可回滚**：提供便捷的状态恢复功能

## 后续规划

1. 增加操作日志分析功能
2. 实现日志数据加密存储
3. 支持分布式部署方案
4. 完善监控和告警机制

------

