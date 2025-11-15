package com.census.dao;

import com.census.model.DictItem;
import com.census.util.DatabaseConnectionManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DictionaryDAO {

    public List<DictItem> getEthnicityList() throws SQLException {
        return getDictList("SELECT id, ethnicity_name FROM dict_ethnicity ORDER BY id");
    }

    public List<DictItem> getEducationList() throws SQLException {
        return getDictList("SELECT id, education_level FROM dict_education ORDER BY level_order");
    }

    public List<DictItem> getMaritalStatusList() throws SQLException {
        return getDictList("SELECT id, status_name FROM dict_marital_status ORDER BY id");
    }

    public List<DictItem> getHouseholdTypeList() throws SQLException {
        return getDictList("SELECT id, type_name FROM dict_household_type ORDER BY id");
    }

    public List<DictItem> getProvinceList() throws SQLException {
        return getDictList("SELECT id, province_name FROM dict_province ORDER BY id");
    }

    private List<DictItem> getDictList(String sql) throws SQLException {
        List<DictItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnectionManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                DictItem item = new DictItem();
                item.setId(rs.getInt(1));
                item.setName(rs.getString(2));
                list.add(item);
            }
        }
        return list;
    }
}