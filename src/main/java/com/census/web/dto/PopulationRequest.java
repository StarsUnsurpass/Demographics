package com.census.web.dto;

import com.census.model.Population;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public class PopulationRequest {
    private String idCard;
    private String name;
    private String formerName;
    private String gender;
    private String birthDate;
    private Integer ethnicityId;
    private Integer maritalStatusId;
    private Integer educationId;
    private Integer householdProvinceId;
    private String householdCity;
    private String householdDistrict;
    private String householdAddress;
    private Integer residenceProvinceId;
    private String residenceCity;
    private String residenceDistrict;
    private String residenceAddress;
    private Integer householdTypeId;
    private String monthlyIncome;
    private String housingArea;
    private String collectorId;
    private String dataSource;

    public static PopulationRequest fromForm(Map<String, String> form) {
        PopulationRequest request = new PopulationRequest();
        request.idCard = form.get("idCard");
        request.name = form.get("name");
        request.formerName = form.get("formerName");
        request.gender = form.get("gender");
        request.birthDate = form.get("birthDate");
        request.ethnicityId = parseInteger(form.get("ethnicityId"));
        request.maritalStatusId = parseInteger(form.get("maritalStatusId"));
        request.educationId = parseInteger(form.get("educationId"));
        request.householdProvinceId = parseInteger(form.get("householdProvinceId"));
        request.householdCity = form.get("householdCity");
        request.householdDistrict = form.get("householdDistrict");
        request.householdAddress = form.get("householdAddress");
        request.residenceProvinceId = parseInteger(form.get("residenceProvinceId"));
        request.residenceCity = form.get("residenceCity");
        request.residenceDistrict = form.get("residenceDistrict");
        request.residenceAddress = form.get("residenceAddress");
        request.householdTypeId = parseInteger(form.get("householdTypeId"));
        request.monthlyIncome = form.get("monthlyIncome");
        request.housingArea = form.get("housingArea");
        request.collectorId = form.get("collectorId");
        request.dataSource = form.get("dataSource");
        return request;
    }

    public Population toPopulation() {
        Population population = new Population();
        population.setIdCard(requireText(idCard, "身份证号"));
        if (population.getIdCard().length() != 18) {
            throw new IllegalArgumentException("身份证号必须是18位");
        }
        population.setName(requireText(name, "姓名"));
        population.setFormerName(blankToNull(formerName));
        population.setGender(requireText(gender, "性别"));
        population.setBirthDate(LocalDate.parse(requireText(birthDate, "出生日期")));
        population.setEthnicityId(requireNumber(ethnicityId, "民族").intValue());
        population.setMaritalStatusId(requireNumber(maritalStatusId, "婚姻状况").intValue());
        population.setEducationId(requireNumber(educationId, "教育程度").intValue());
        population.setHouseholdProvinceId(requireNumber(householdProvinceId, "户籍省份").intValue());
        population.setHouseholdCity(blankToNull(householdCity));
        population.setHouseholdDistrict(blankToNull(householdDistrict));
        population.setHouseholdAddress(blankToNull(householdAddress));

        if (residenceProvinceId != null) {
            population.setResidenceProvinceId(residenceProvinceId);
        }
        population.setResidenceCity(blankToNull(residenceCity));
        population.setResidenceDistrict(blankToNull(residenceDistrict));
        population.setResidenceAddress(blankToNull(residenceAddress));

        population.setHouseholdTypeId(requireNumber(householdTypeId, "户口类型").intValue());
        population.setMonthlyIncome(parseDecimal(monthlyIncome));
        population.setHousingArea(parseDecimal(housingArea));
        population.setCollectorId(requireText(collectorId, "采集员学号"));
        population.setDataSource(blankToDefault(dataSource, "WEB_PORTAL"));
        return population;
    }

    private static String requireText(String value, String label) {
        String v = blankToNull(value);
        if (v == null) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        return v;
    }

    private static Number requireNumber(Number value, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        return value;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private static String blankToDefault(String value, String defaultValue) {
        String v = blankToNull(value);
        return v == null ? defaultValue : v;
    }

    private static BigDecimal parseDecimal(String value) {
        String v = blankToNull(value);
        if (v == null) {
            return null;
        }
        try {
            return new BigDecimal(v);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("金额/面积格式不正确: " + value);
        }
    }

    private static Integer parseInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("数字格式错误: " + value);
        }
    }
}
