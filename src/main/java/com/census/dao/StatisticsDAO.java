package com.census.dao;

import com.census.util.DatabaseConnectionManager;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class StatisticsDAO {

    public Map<String, Object> getBasicStatistics() throws SQLException {
        Map<String, Object> stats = new HashMap<>();
        String sql = "SELECT " +
                     "COUNT(*) as total, " +
                     "SUM(CASE WHEN gender = '男' THEN 1 ELSE 0 END) as male, " +
                     "SUM(CASE WHEN gender = '女' THEN 1 ELSE 0 END) as female, " +
                     "ROUND(SUM(CASE WHEN gender = '男' THEN 1 ELSE 0 END) * 100.0 / " +
                     "NULLIF(SUM(CASE WHEN gender = '女' THEN 1 ELSE 0 END), 0), 2) as sex_ratio, " +
                     "ROUND(AVG(YEAR(CURDATE()) - YEAR(birth_date)), 1) as avg_age " +
                     "FROM population WHERE is_active = TRUE";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                stats.put("total", rs.getLong("total"));
                stats.put("male", rs.getLong("male"));
                stats.put("female", rs.getLong("female"));
                stats.put("sexRatio", rs.getDouble("sex_ratio"));
                stats.put("avgAge", rs.getDouble("avg_age"));
            }
        }
        return stats;
    }

    public Map<String, Long> getAgeGroupStatistics() throws SQLException {
        Map<String, Long> stats = new HashMap<>();
        String sql = "SELECT age_group, SUM(population_count) as count FROM v_age_structure GROUP BY age_group";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                stats.put(rs.getString("age_group"), rs.getLong("count"));
            }
        }
        return stats;
    }

    public Map<String, Long> getEducationStatistics() throws SQLException {
        Map<String, Long> stats = new HashMap<>();
        String sql = "SELECT education_level, population_count FROM v_education_statistics";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                stats.put(rs.getString("education_level"), rs.getLong("population_count"));
            }
        }
        return stats;
    }

    public Map<String, Long> getProvinceStatistics() throws SQLException {
        Map<String, Long> stats = new HashMap<>();
        String sql = "SELECT province_name, population_count FROM v_province_statistics ORDER BY population_count DESC LIMIT 10";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                stats.put(rs.getString("province_name"), rs.getLong("population_count"));
            }
        }
        return stats;
    }

    public Map<String, Long> getCollectorRanking() throws SQLException {
        Map<String, Long> stats = new HashMap<>();
        String sql = "SELECT collector_id, collected_count FROM v_collector_ranking ORDER BY collected_count DESC LIMIT 10";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                stats.put(rs.getString("collector_id"), rs.getLong("collected_count"));
            }
        }
        return stats;
    }

    public void saveStatisticsToTable(String statType, Map<String, Long> data) throws SQLException {
        String sql = "INSERT INTO population_statistics (stat_type, stat_dimension, dimension_value, stat_count, stat_date) " +
                     "VALUES (?, ?, ?, ?, CURDATE())";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (Map.Entry<String, Long> entry : data.entrySet()) {
                stmt.setString(1, statType);
                stmt.setString(2, statType + "_dimension");
                stmt.setString(3, entry.getKey());
                stmt.setLong(4, entry.getValue());
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }
}