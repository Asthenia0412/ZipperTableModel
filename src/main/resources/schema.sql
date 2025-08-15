CREATE TABLE user_operation_log (
                                    log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                    user_id VARCHAR(50) NOT NULL,
                                    operation_type VARCHAR(20) NOT NULL,
                                    operation_object VARCHAR(50) NOT NULL,
                                    object_id VARCHAR(50) NOT NULL,
                                    before_state TEXT,
                                    after_state TEXT,
                                    version_start TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    version_end DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59',  -- 改为 DATETIME
                                    is_current BOOLEAN NOT NULL DEFAULT TRUE,
                                    created_by VARCHAR(50) NOT NULL,
                                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    INDEX idx_user_id (user_id),
                                    INDEX idx_operation_type (operation_type),
                                    INDEX idx_version (version_start, version_end),
                                    INDEX idx_is_current (is_current)
);