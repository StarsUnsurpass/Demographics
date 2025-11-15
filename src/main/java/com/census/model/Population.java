package com.census.model;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;

public class Population {
    private Long id;
    private String idCard;
    private String name;
    private String formerName;
    private String gender;
    private LocalDate birthDate;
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
    private BigDecimal monthlyIncome;
    private BigDecimal housingArea;
    private String collectorId;
    private Timestamp collectionDate;
    private String dataSource;
    private Boolean isActive;
    private Boolean isVerified;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // 扩展字段（用于显示）
    private String ethnicityName;
    private String educationLevel;
    private String maritalStatusName;
    private String householdProvinceName;
    private String residenceProvinceName;
    private String householdTypeName;
    private Integer age;

    public Population() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIdCard() { return idCard; }
    public void setIdCard(String idCard) { this.idCard = idCard; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFormerName() { return formerName; }
    public void setFormerName(String formerName) { this.formerName = formerName; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public Integer getEthnicityId() { return ethnicityId; }
    public void setEthnicityId(Integer ethnicityId) { this.ethnicityId = ethnicityId; }

    public Integer getMaritalStatusId() { return maritalStatusId; }
    public void setMaritalStatusId(Integer maritalStatusId) { this.maritalStatusId = maritalStatusId; }

    public Integer getEducationId() { return educationId; }
    public void setEducationId(Integer educationId) { this.educationId = educationId; }

    public Integer getHouseholdProvinceId() { return householdProvinceId; }
    public void setHouseholdProvinceId(Integer householdProvinceId) { this.householdProvinceId = householdProvinceId; }

    public String getHouseholdCity() { return householdCity; }
    public void setHouseholdCity(String householdCity) { this.householdCity = householdCity; }

    public String getHouseholdDistrict() { return householdDistrict; }
    public void setHouseholdDistrict(String householdDistrict) { this.householdDistrict = householdDistrict; }

    public String getHouseholdAddress() { return householdAddress; }
    public void setHouseholdAddress(String householdAddress) { this.householdAddress = householdAddress; }

    public Integer getResidenceProvinceId() { return residenceProvinceId; }
    public void setResidenceProvinceId(Integer residenceProvinceId) { this.residenceProvinceId = residenceProvinceId; }

    public String getResidenceCity() { return residenceCity; }
    public void setResidenceCity(String residenceCity) { this.residenceCity = residenceCity; }

    public String getResidenceDistrict() { return residenceDistrict; }
    public void setResidenceDistrict(String residenceDistrict) { this.residenceDistrict = residenceDistrict; }

    public String getResidenceAddress() { return residenceAddress; }
    public void setResidenceAddress(String residenceAddress) { this.residenceAddress = residenceAddress; }

    public Integer getHouseholdTypeId() { return householdTypeId; }
    public void setHouseholdTypeId(Integer householdTypeId) { this.householdTypeId = householdTypeId; }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }

    public BigDecimal getHousingArea() { return housingArea; }
    public void setHousingArea(BigDecimal housingArea) { this.housingArea = housingArea; }

    public String getCollectorId() { return collectorId; }
    public void setCollectorId(String collectorId) { this.collectorId = collectorId; }

    public Timestamp getCollectionDate() { return collectionDate; }
    public void setCollectionDate(Timestamp collectionDate) { this.collectionDate = collectionDate; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public Boolean getIsVerified() { return isVerified; }
    public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    // 扩展字段
    public String getEthnicityName() { return ethnicityName; }
    public void setEthnicityName(String ethnicityName) { this.ethnicityName = ethnicityName; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public String getMaritalStatusName() { return maritalStatusName; }
    public void setMaritalStatusName(String maritalStatusName) { this.maritalStatusName = maritalStatusName; }

    public String getHouseholdProvinceName() { return householdProvinceName; }
    public void setHouseholdProvinceName(String householdProvinceName) { this.householdProvinceName = householdProvinceName; }

    public String getResidenceProvinceName() { return residenceProvinceName; }
    public void setResidenceProvinceName(String residenceProvinceName) { this.residenceProvinceName = residenceProvinceName; }

    public String getHouseholdTypeName() { return householdTypeName; }
    public void setHouseholdTypeName(String householdTypeName) { this.householdTypeName = householdTypeName; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
}