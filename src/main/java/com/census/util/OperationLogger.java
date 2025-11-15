package com.census.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class OperationLogger {
    private static final Logger logger = LoggerFactory.getLogger(OperationLogger.class);

    public void log(String operationType, String tableName, int recordCount, long executionTimeMs, String remark) {
        String sql = "INSERT INTO operation_log (operation_type, operation_desc, table_name, " +
                     "record_count, execution_time_ms, status, operator_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, operationType);
            stmt.setString(2, remark);
            stmt.setString(3, tableName);
            stmt.setInt(4, recordCount);
            stmt.setLong(5, executionTimeMs);
            stmt.setString(6, recordCount > 0 ? "成功" : "失败");
            stmt.setString(7, Thread.currentThread().getName());

            stmt.executeUpdate();
        } catch (SQLException e) {
            logger.error("记录操作日志失败", e);
        }
    }
}