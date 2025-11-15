package com.census.dao;

import com.census.model.Population;
import com.census.util.DatabaseConnectionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PopulationDAO {
    private static final Logger logger = LoggerFactory.getLogger(PopulationDAO.class);

    public Long insert(Population population) throws SQLException {
        String sql = "INSERT INTO population (id_card, name, former_name, gender, birth_date, " +
                     "ethnicity_id, marital_status_id, education_id, household_province_id, " +
                     "household_city, household_district, household_address, residence_province_id, " +
                     "residence_city, residence_district, residence_address, household_type_id, " +
                     "monthly_income, housing_area, collector_id, data_source) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            int idx = 1;
            stmt.setString(idx++, population.getIdCard());
            stmt.setString(idx++, population.getName());
            stmt.setString(idx++, population.getFormerName());
            stmt.setString(idx++, population.getGender());
            stmt.setDate(idx++, Date.valueOf(population.getBirthDate()));
            stmt.setInt(idx++, population.getEthnicityId());
            stmt.setInt(idx++, population.getMaritalStatusId());
            stmt.setInt(idx++, population.getEducationId());
            stmt.setInt(idx++, population.getHouseholdProvinceId());
            stmt.setString(idx++, population.getHouseholdCity());
            stmt.setString(idx++, population.getHouseholdDistrict());
            stmt.setString(idx++, population.getHouseholdAddress());
            stmt.setObject(idx++, population.getResidenceProvinceId());
            stmt.setString(idx++, population.getResidenceCity());
            stmt.setString(idx++, population.getResidenceDistrict());
            stmt.setString(idx++, population.getResidenceAddress());
            stmt.setInt(idx++, population.getHouseholdTypeId());
            stmt.setBigDecimal(idx++, population.getMonthlyIncome());
            stmt.setBigDecimal(idx++, population.getHousingArea());
            stmt.setString(idx++, population.getCollectorId());
            stmt.setString(idx++, population.getDataSource());

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return null;
    }

    public List<Population> queryWithDetail(String condition, int limit) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE 1=1 " + 
                     (condition != null ? condition : "") +
                     (limit > 0 ? " LIMIT " + limit : "");

        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Population p = new Population();
                p.setId(rs.getLong("id"));
                p.setIdCard(rs.getString("id_card"));
                p.setName(rs.getString("name"));
                p.setGender(rs.getString("gender"));
                p.setBirthDate(rs.getDate("birth_date").toLocalDate());
                p.setAge(rs.getInt("age"));
                p.setEthnicityName(rs.getString("ethnicity_name"));
                p.setEducationLevel(rs.getString("education_level"));
                p.setMaritalStatusName(rs.getString("marital_status"));
                p.setHouseholdProvinceName(rs.getString("household_province"));
                p.setCollectorId(rs.getString("collector_id"));
                p.setDataSource(rs.getString("data_source"));
                list.add(p);
            }
        }
        return list;
    }

    public long countTotal() throws SQLException {
        String sql = "SELECT COUNT(*) FROM population WHERE is_active = TRUE";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        return 0;
    }

    public void batchInsert(List<Population> populations) throws SQLException {
        String sql = "INSERT INTO population (id_card, name, former_name, gender, birth_date, " +
                     "ethnicity_id, marital_status_id, education_id, household_province_id, " +
                     "household_city, household_address, household_type_id, " +
                     "collector_id, data_source) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DatabaseConnectionManager.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                for (Population p : populations) {
                    int idx = 1;
                    stmt.setString(idx++, p.getIdCard());
                    stmt.setString(idx++, p.getName());
                    stmt.setString(idx++, p.getFormerName());
                    stmt.setString(idx++, p.getGender());
                    stmt.setDate(idx++, Date.valueOf(p.getBirthDate()));
                    stmt.setInt(idx++, p.getEthnicityId());
                    stmt.setInt(idx++, p.getMaritalStatusId());
                    stmt.setInt(idx++, p.getEducationId());
                    stmt.setInt(idx++, p.getHouseholdProvinceId());
                    stmt.setString(idx++, p.getHouseholdCity());
                    stmt.setString(idx++, p.getHouseholdAddress());
                    stmt.setInt(idx++, p.getHouseholdTypeId());
                    stmt.setString(idx++, p.getCollectorId());
                    stmt.setString(idx++, p.getDataSource());
                    stmt.addBatch();
                }
                stmt.executeBatch();
                conn.commit();
            }
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    /**
     * 将指定来源表中的人口数据复制到population主表
     */
    public int copyFromSourceTable(String sourceTable, int limit,
                                   String defaultCollectorId,
                                   String defaultDataSource) throws SQLException {
        if (sourceTable == null || !sourceTable.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("非法来源表名: " + sourceTable);
        }

        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO population (")
           .append("id_card, name, former_name, gender, birth_date, ")
           .append("ethnicity_id, marital_status_id, education_id, ")
           .append("household_province_id, household_city, household_district, household_address, ")
           .append("residence_province_id, residence_city, residence_district, residence_address, ")
           .append("household_type_id, monthly_income, housing_area, collector_id, data_source)")
           .append(" SELECT ")
           .append("src.id_card, src.name, src.former_name, src.gender, src.birth_date, ")
           .append("src.ethnicity_id, src.marital_status_id, src.education_id, ")
           .append("src.household_province_id, src.household_city, src.household_district, src.household_address, ")
           .append("src.residence_province_id, src.residence_city, src.residence_district, src.residence_address, ")
           .append("src.household_type_id, src.monthly_income, src.housing_area, ")
           .append("COALESCE(src.collector_id, ?), COALESCE(src.data_source, ?)")
           .append(" FROM ").append(sourceTable).append(" src ")
           .append("WHERE NOT EXISTS (SELECT 1 FROM population p WHERE p.id_card = src.id_card)");

        if (limit > 0) {
            sql.append(" LIMIT ?");
        }

        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setString(1, defaultCollectorId);
            stmt.setString(2, defaultDataSource);
            if (limit > 0) {
                stmt.setInt(3, limit);
            }
            return stmt.executeUpdate();
        }
    }

    public boolean archiveDeceased(String idCard, Date deathDate, String operator) throws SQLException {
        try (Connection conn = DatabaseConnectionManager.getConnection();
             CallableStatement stmt = conn.prepareCall("{CALL sp_process_death_registration(?, ?, ?, ?)}")) {
            stmt.setString(1, idCard);
            stmt.setDate(2, deathDate);
            stmt.setString(3, "自然死亡");
            stmt.setString(4, operator);
            stmt.execute();
            return true;
        } catch (SQLException e) {
            logger.error("归档死亡人口失败: " + idCard, e);
            return false;
        }
    }

    /**
     * 根据ID删除人口记录（逻辑删除）
     */
    public boolean deleteById(Long id) throws SQLException {
        String sql = "UPDATE population SET is_active = FALSE WHERE id = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            int rows = stmt.executeUpdate();
            return rows > 0;
        }
    }

    /**
     * 根据身份证号删除人口记录（逻辑删除）
     */
    public boolean deleteByIdCard(String idCard) throws SQLException {
        String sql = "UPDATE population SET is_active = FALSE WHERE id_card = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idCard);
            int rows = stmt.executeUpdate();
            return rows > 0;
        }
    }

    /**
     * 根据姓名删除人口记录（逻辑删除，可能删除多条）
     */
    public int deleteByName(String name) throws SQLException {
        String sql = "UPDATE population SET is_active = FALSE WHERE name = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name);
            return stmt.executeUpdate();
        }
    }

    /**
     * 更新人口记录
     */
    public boolean update(Population population) throws SQLException {
        String sql = "UPDATE population SET name = ?, former_name = ?, gender = ?, birth_date = ?, " +
                     "ethnicity_id = ?, marital_status_id = ?, education_id = ?, " +
                     "household_province_id = ?, household_city = ?, household_district = ?, " +
                     "household_address = ?, residence_province_id = ?, residence_city = ?, " +
                     "residence_district = ?, residence_address = ?, household_type_id = ?, " +
                     "monthly_income = ?, housing_area = ? " +
                     "WHERE id = ? AND is_active = TRUE";

        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            int idx = 1;
            stmt.setString(idx++, population.getName());
            stmt.setString(idx++, population.getFormerName());
            stmt.setString(idx++, population.getGender());
            stmt.setDate(idx++, Date.valueOf(population.getBirthDate()));
            stmt.setInt(idx++, population.getEthnicityId());
            stmt.setInt(idx++, population.getMaritalStatusId());
            stmt.setInt(idx++, population.getEducationId());
            stmt.setInt(idx++, population.getHouseholdProvinceId());
            stmt.setString(idx++, population.getHouseholdCity());
            stmt.setString(idx++, population.getHouseholdDistrict());
            stmt.setString(idx++, population.getHouseholdAddress());
            stmt.setObject(idx++, population.getResidenceProvinceId());
            stmt.setString(idx++, population.getResidenceCity());
            stmt.setString(idx++, population.getResidenceDistrict());
            stmt.setString(idx++, population.getResidenceAddress());
            stmt.setInt(idx++, population.getHouseholdTypeId());
            stmt.setBigDecimal(idx++, population.getMonthlyIncome());
            stmt.setBigDecimal(idx++, population.getHousingArea());
            stmt.setLong(idx++, population.getId());

            int rows = stmt.executeUpdate();
            return rows > 0;
        }
    }

    /**
     * 根据ID查询单条记录
     */
    public Population findById(Long id) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE id = ?";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPopulation(rs);
                }
            }
        }
        return null;
    }

    /**
     * 根据身份证号查询
     */
    public Population findByIdCard(String idCard) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE id_card = ?";
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, idCard);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToPopulation(rs);
                }
            }
        }
        return null;
    }

    /**
     * 根据姓名模糊查询
     */
    public List<Population> findByName(String name) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE name LIKE ?";
        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + name + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToPopulation(rs));
                }
            }
        }
        return list;
    }

    /**
     * 根据性别查询
     */
    public List<Population> findByGender(String gender, int limit) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE gender = ?" +
                     (limit > 0 ? " LIMIT " + limit : "");
        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, gender);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToPopulation(rs));
                }
            }
        }
        return list;
    }

    /**
     * 根据省份查询
     */
    public List<Population> findByProvince(String provinceName, int limit) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE household_province = ?" +
                     (limit > 0 ? " LIMIT " + limit : "");
        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, provinceName);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToPopulation(rs));
                }
            }
        }
        return list;
    }

    /**
     * 根据年龄范围查询
     */
    public List<Population> findByAgeRange(int minAge, int maxAge, int limit) throws SQLException {
        String sql = "SELECT * FROM v_population_detail WHERE age BETWEEN ? AND ?" +
                     (limit > 0 ? " LIMIT " + limit : "");
        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, minAge);
            stmt.setInt(2, maxAge);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToPopulation(rs));
                }
            }
        }
        return list;
    }

    /**
     * 组合条件查询
     */
    public List<Population> findByConditions(String idCard, String name, String gender,
                                             String province, Integer minAge, Integer maxAge,
                                             int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM v_population_detail WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (idCard != null && !idCard.trim().isEmpty()) {
            sql.append(" AND id_card = ?");
            params.add(idCard);
        }
        if (name != null && !name.trim().isEmpty()) {
            sql.append(" AND name LIKE ?");
            params.add("%" + name + "%");
        }
        if (gender != null && !gender.trim().isEmpty()) {
            sql.append(" AND gender = ?");
            params.add(gender);
        }
        if (province != null && !province.trim().isEmpty()) {
            sql.append(" AND household_province = ?");
            params.add(province);
        }
        if (minAge != null && maxAge != null) {
            sql.append(" AND age BETWEEN ? AND ?");
            params.add(minAge);
            params.add(maxAge);
        }

        if (limit > 0) {
            sql.append(" LIMIT ").append(limit);
        }

        List<Population> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToPopulation(rs));
                }
            }
        }
        return list;
    }

    /**
     * 将ResultSet映射到Population对象
     */
    private Population mapResultSetToPopulation(ResultSet rs) throws SQLException {
        Population p = new Population();
        p.setId(rs.getLong("id"));
        p.setIdCard(rs.getString("id_card"));
        p.setName(rs.getString("name"));
        p.setFormerName(rs.getString("former_name"));
        p.setGender(rs.getString("gender"));
        p.setBirthDate(rs.getDate("birth_date").toLocalDate());
        p.setAge(rs.getInt("age"));
        p.setEthnicityName(rs.getString("ethnicity_name"));
        p.setEducationLevel(rs.getString("education_level"));
        p.setMaritalStatusName(rs.getString("marital_status"));
        p.setHouseholdProvinceName(rs.getString("household_province"));
        p.setHouseholdCity(rs.getString("household_city"));
        p.setHouseholdDistrict(rs.getString("household_district"));
        p.setHouseholdAddress(rs.getString("household_address"));

        String residenceProvince = rs.getString("residence_province");
        if (residenceProvince != null) {
            p.setResidenceProvinceName(residenceProvince);
        }
        p.setResidenceCity(rs.getString("residence_city"));
        p.setResidenceDistrict(rs.getString("residence_district"));
        p.setResidenceAddress(rs.getString("residence_address"));

        p.setHouseholdTypeName(rs.getString("household_type"));

        BigDecimal monthlyIncome = rs.getBigDecimal("monthly_income");
        if (monthlyIncome != null) {
            p.setMonthlyIncome(monthlyIncome);
        }

        BigDecimal housingArea = rs.getBigDecimal("housing_area");
        if (housingArea != null) {
            p.setHousingArea(housingArea);
        }

        p.setCollectorId(rs.getString("collector_id"));
        p.setDataSource(rs.getString("data_source"));

        return p;
    }
}
