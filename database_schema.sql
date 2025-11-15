-- ====================================================================
-- 大规模人口普查系统数据库设计
-- ====================================================================

-- 删除并重新创建数据库（确保全新环境）
DROP DATABASE IF EXISTS census_system;
CREATE DATABASE census_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE census_system;

-- ====================================================================
-- 1. 基础数据字典表 (用于完整性约束)
-- ====================================================================

-- 民族字典表
CREATE TABLE IF NOT EXISTS dict_ethnicity (
    id INT PRIMARY KEY AUTO_INCREMENT,
    ethnicity_name VARCHAR(50) NOT NULL UNIQUE COMMENT '民族名称'
) COMMENT='民族字典表';

INSERT IGNORE INTO dict_ethnicity (ethnicity_name) VALUES
('汉族'), ('壮族'), ('回族'), ('满族'), ('维吾尔族'),
('苗族'), ('彝族'), ('土家族'), ('藏族'), ('蒙古族'),
('侗族'), ('布依族'), ('瑶族'), ('白族'), ('朝鲜族'),
('哈尼族'), ('黎族'), ('哈萨克族'), ('傣族'), ('畲族'),
('其他');

-- 教育程度字典表
CREATE TABLE IF NOT EXISTS dict_education (
    id INT PRIMARY KEY AUTO_INCREMENT,
    education_level VARCHAR(50) NOT NULL UNIQUE COMMENT '教育程度',
    level_order INT NOT NULL COMMENT '等级顺序'
) COMMENT='教育程度字典表';

INSERT IGNORE INTO dict_education (education_level, level_order) VALUES
('未上过学', 0), ('小学', 1), ('初中', 2), ('高中', 3),
('大专', 4), ('本科', 5), ('硕士及以上', 6);

-- 婚姻状况字典表
CREATE TABLE IF NOT EXISTS dict_marital_status (
    id INT PRIMARY KEY AUTO_INCREMENT,
    status_name VARCHAR(50) NOT NULL UNIQUE COMMENT '婚姻状况'
) COMMENT='婚姻状况字典表';

INSERT IGNORE INTO dict_marital_status (status_name) VALUES
('未婚'), ('已婚(初婚)'), ('已婚(再婚)'), ('离异'), ('丧偶');

-- 户口类型字典表
CREATE TABLE IF NOT EXISTS dict_household_type (
    id INT PRIMARY KEY AUTO_INCREMENT,
    type_name VARCHAR(50) NOT NULL UNIQUE COMMENT '户口类型'
) COMMENT='户口类型字典表';

INSERT IGNORE INTO dict_household_type (type_name) VALUES
('家庭户'), ('集体户');

-- 省份字典表
CREATE TABLE IF NOT EXISTS dict_province (
    id INT PRIMARY KEY AUTO_INCREMENT,
    province_name VARCHAR(50) NOT NULL UNIQUE COMMENT '省份名称',
    province_code VARCHAR(10) NOT NULL UNIQUE COMMENT '省份编码'
) COMMENT='省份字典表';

INSERT IGNORE INTO dict_province (province_name, province_code) VALUES
('北京', '110000'), ('天津', '120000'), ('河北', '130000'), ('山西', '140000'),
('内蒙古', '150000'), ('辽宁', '210000'), ('吉林', '220000'), ('黑龙江', '230000'),
('上海', '310000'), ('江苏', '320000'), ('浙江', '330000'), ('安徽', '340000'),
('福建', '350000'), ('江西', '360000'), ('山东', '370000'), ('河南', '410000'),
('湖北', '420000'), ('湖南', '430000'), ('广东', '440000'), ('广西', '450000'),
('海南', '460000'), ('重庆', '500000'), ('四川', '510000'), ('贵州', '520000'),
('云南', '530000'), ('西藏', '540000'), ('陕西', '610000'), ('甘肃', '620000'),
('青海', '630000'), ('宁夏', '640000'), ('新疆', '650000'), ('香港', '810000'),
('澳门', '820000'), ('台湾', '710000');

-- ====================================================================
-- 2. 核心业务表
-- ====================================================================

-- 人口信息表（主表）
CREATE TABLE IF NOT EXISTS population (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    id_card VARCHAR(18) NOT NULL UNIQUE COMMENT '身份证号码',
    name VARCHAR(100) NOT NULL COMMENT '姓名',
    former_name VARCHAR(100) COMMENT '曾用名',
    gender ENUM('男', '女') NOT NULL COMMENT '性别',
    birth_date DATE NOT NULL COMMENT '出生日期',
    ethnicity_id INT NOT NULL COMMENT '民族ID',
    marital_status_id INT NOT NULL COMMENT '婚姻状况ID',
    education_id INT NOT NULL COMMENT '教育程度ID',

    -- 户籍信息
    household_province_id INT NOT NULL COMMENT '户籍省份ID',
    household_city VARCHAR(100) COMMENT '户籍城市',
    household_district VARCHAR(100) COMMENT '户籍区县',
    household_address TEXT COMMENT '户籍详细地址',

    -- 居住信息
    residence_province_id INT COMMENT '现居住省份ID',
    residence_city VARCHAR(100) COMMENT '现居住城市',
    residence_district VARCHAR(100) COMMENT '现居住区县',
    residence_address TEXT COMMENT '现居住详细地址',

    household_type_id INT NOT NULL COMMENT '户口类型ID',

    -- 扩展信息
    monthly_income DECIMAL(10, 2) COMMENT '月收入',
    housing_area DECIMAL(10, 2) COMMENT '住房面积(平方米)',

    -- 数据溯源信息
    collector_id VARCHAR(50) NOT NULL COMMENT '数据采集员ID(学号)',
    collection_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '采集时间',
    data_source ENUM('手工录入', '批量导入', '部门对接', '自主填报') NOT NULL COMMENT '数据来源',

    -- 数据状态
    is_active BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否有效（用于逻辑删除）',
    is_verified BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已核验',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    FOREIGN KEY (ethnicity_id) REFERENCES dict_ethnicity(id),
    FOREIGN KEY (marital_status_id) REFERENCES dict_marital_status(id),
    FOREIGN KEY (education_id) REFERENCES dict_education(id),
    FOREIGN KEY (household_type_id) REFERENCES dict_household_type(id),
    FOREIGN KEY (household_province_id) REFERENCES dict_province(id),
    FOREIGN KEY (residence_province_id) REFERENCES dict_province(id)
) COMMENT='人口信息表';

-- 死亡人口归档表
CREATE TABLE IF NOT EXISTS population_deceased (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    id_card VARCHAR(18) NOT NULL UNIQUE COMMENT '身份证号码',
    name VARCHAR(100) NOT NULL COMMENT '姓名',
    former_name VARCHAR(100) COMMENT '曾用名',
    gender ENUM('男', '女') NOT NULL COMMENT '性别',
    birth_date DATE NOT NULL COMMENT '出生日期',
    death_date DATE NOT NULL COMMENT '死亡日期',
    ethnicity_id INT NOT NULL COMMENT '民族ID',
    marital_status_id INT NOT NULL COMMENT '婚姻状况ID',
    education_id INT NOT NULL COMMENT '教育程度ID',

    household_province_id INT NOT NULL COMMENT '户籍省份ID',
    household_city VARCHAR(100) COMMENT '户籍城市',
    household_address TEXT COMMENT '户籍详细地址',

    archived_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '归档时间',
    archived_by VARCHAR(50) COMMENT '归档操作员',

    FOREIGN KEY (ethnicity_id) REFERENCES dict_ethnicity(id),
    FOREIGN KEY (marital_status_id) REFERENCES dict_marital_status(id),
    FOREIGN KEY (education_id) REFERENCES dict_education(id),
    FOREIGN KEY (household_province_id) REFERENCES dict_province(id)
) COMMENT='死亡人口归档表';

-- 死亡登记信息表
CREATE TABLE IF NOT EXISTS death_registration (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    id_card VARCHAR(18) NOT NULL COMMENT '身份证号码',
    death_date DATE NOT NULL COMMENT '死亡日期',
    death_reason VARCHAR(200) COMMENT '死亡原因',
    registration_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
    registered_by VARCHAR(50) COMMENT '登记机关',
    is_processed BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已处理',
    processed_date DATETIME COMMENT '处理时间',

    INDEX idx_id_card (id_card),
    INDEX idx_is_processed (is_processed)
) COMMENT='死亡登记信息表';

-- 数据来源表（用于批量导入跟踪）
CREATE TABLE IF NOT EXISTS import_source (
    id INT PRIMARY KEY AUTO_INCREMENT,
    source_name VARCHAR(100) NOT NULL COMMENT '来源表名称',
    source_type VARCHAR(50) COMMENT '来源类型',
    import_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导入时间',
    record_count INT NOT NULL DEFAULT 0 COMMENT '导入记录数',
    status ENUM('待处理', '处理中', '已完成', '失败') NOT NULL DEFAULT '待处理' COMMENT '处理状态',
    description TEXT COMMENT '描述信息'
) COMMENT='数据来源表';

-- ====================================================================
-- 3. 数据处理表
-- ====================================================================

-- 数据异常记录表
CREATE TABLE IF NOT EXISTS data_anomaly (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    population_id BIGINT COMMENT '人口ID',
    id_card VARCHAR(18) COMMENT '身份证号',
    anomaly_type VARCHAR(50) NOT NULL COMMENT '异常类型',
    anomaly_description TEXT COMMENT '异常描述',
    field_name VARCHAR(50) COMMENT '异常字段',
    field_value TEXT COMMENT '异常值',
    detected_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '检测时间',
    is_resolved BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已解决',
    resolved_date DATETIME COMMENT '解决时间',
    resolved_by VARCHAR(50) COMMENT '解决人',

    INDEX idx_population_id (population_id),
    INDEX idx_is_resolved (is_resolved)
) COMMENT='数据异常记录表';

-- 重复数据记录表
CREATE TABLE IF NOT EXISTS duplicate_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    id_card VARCHAR(18) NOT NULL COMMENT '身份证号',
    duplicate_count INT NOT NULL COMMENT '重复次数',
    population_ids TEXT COMMENT '重复记录的ID列表',
    detected_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '检测时间',
    is_merged BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已合并',
    merged_date DATETIME COMMENT '合并时间',

    INDEX idx_id_card (id_card),
    INDEX idx_is_merged (is_merged)
) COMMENT='重复数据记录表';

-- ====================================================================
-- 4. 数据分析统计表
-- ====================================================================

-- 人口统计结果表
CREATE TABLE IF NOT EXISTS population_statistics (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    stat_type VARCHAR(50) NOT NULL COMMENT '统计类型',
    stat_dimension VARCHAR(50) COMMENT '统计维度',
    dimension_value VARCHAR(100) COMMENT '维度值',
    stat_count BIGINT NOT NULL COMMENT '统计数量',
    stat_percentage DECIMAL(5, 2) COMMENT '占比(%)',
    stat_date DATE NOT NULL COMMENT '统计日期',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_stat_type (stat_type),
    INDEX idx_stat_date (stat_date),
    INDEX idx_dimension (stat_dimension, dimension_value)
) COMMENT='人口统计结果表';

-- ====================================================================
-- 5. 系统管理表
-- ====================================================================

-- 操作日志表
CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operation_type VARCHAR(50) NOT NULL COMMENT '操作类型',
    operation_desc VARCHAR(200) COMMENT '操作描述',
    table_name VARCHAR(50) COMMENT '操作表名',
    record_count INT COMMENT '影响记录数',
    operator_id VARCHAR(50) COMMENT '操作员ID',
    operation_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    execution_time_ms BIGINT COMMENT '执行时间(毫秒)',
    status ENUM('成功', '失败', '部分成功') NOT NULL COMMENT '状态',
    error_message TEXT COMMENT '错误信息',

    INDEX idx_operator (operator_id),
    INDEX idx_operation_time (operation_time),
    INDEX idx_operation_type (operation_type)
) COMMENT='操作日志表';

-- 数据采集员统计表
CREATE TABLE IF NOT EXISTS collector_statistics (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    collector_id VARCHAR(50) NOT NULL UNIQUE COMMENT '采集员ID(学号)',
    collector_name VARCHAR(100) COMMENT '采集员姓名',
    total_collected BIGINT NOT NULL DEFAULT 0 COMMENT '采集总数',
    manual_input_count BIGINT NOT NULL DEFAULT 0 COMMENT '手工录入数',
    batch_import_count BIGINT NOT NULL DEFAULT 0 COMMENT '批量导入数',
    last_collection_date DATETIME COMMENT '最后采集时间',

    INDEX idx_total_collected (total_collected)
) COMMENT='数据采集员统计表';

-- ====================================================================
-- 6. 索引设计（内模式）
-- ====================================================================

-- 人口表核心索引
CREATE INDEX idx_pop_birth_date ON population(birth_date);
CREATE INDEX idx_pop_collector ON population(collector_id);
CREATE INDEX idx_pop_collection_date ON population(collection_date);
CREATE INDEX idx_pop_is_active ON population(is_active);

-- 组合索引（用于常见查询）
CREATE INDEX idx_pop_gender_province ON population(gender, household_province_id);
CREATE INDEX idx_pop_age_group ON population(birth_date, gender);
CREATE INDEX idx_pop_source_collector ON population(data_source, collector_id);

-- 全文索引（用于姓名搜索）
-- CREATE FULLTEXT INDEX idx_pop_name ON population(name);

-- ====================================================================
-- 7. 视图设计（外模式）
-- ====================================================================

-- 人口基本信息视图（脱敏）
CREATE OR REPLACE VIEW v_population_basic AS
SELECT
    p.id,
    CONCAT(SUBSTRING(p.id_card, 1, 6), '********', SUBSTRING(p.id_card, 15, 4)) AS id_card_masked,
    p.name,
    p.gender,
    p.birth_date,
    YEAR(CURDATE()) - YEAR(p.birth_date) AS age,
    e.ethnicity_name,
    ed.education_level,
    ms.status_name AS marital_status,
    prov.province_name AS household_province,
    p.household_city,
    ht.type_name AS household_type,
    p.collection_date
FROM population p
LEFT JOIN dict_ethnicity e ON p.ethnicity_id = e.id
LEFT JOIN dict_education ed ON p.education_id = ed.id
LEFT JOIN dict_marital_status ms ON p.marital_status_id = ms.id
LEFT JOIN dict_province prov ON p.household_province_id = prov.id
LEFT JOIN dict_household_type ht ON p.household_type_id = ht.id
WHERE p.is_active = TRUE;

-- 人口详细信息视图（完整信息，限权限）
CREATE OR REPLACE VIEW v_population_detail AS
SELECT
    p.id,
    p.id_card,
    p.name,
    p.former_name,
    p.gender,
    p.birth_date,
    YEAR(CURDATE()) - YEAR(p.birth_date) AS age,
    CASE
        WHEN YEAR(CURDATE()) - YEAR(p.birth_date) < 15 THEN '0-14岁'
        WHEN YEAR(CURDATE()) - YEAR(p.birth_date) BETWEEN 15 AND 64 THEN '15-64岁'
        ELSE '65岁以上'
    END AS age_group,
    e.ethnicity_name,
    ed.education_level,
    ms.status_name AS marital_status,
    hp.province_name AS household_province,
    p.household_city,
    p.household_district,
    p.household_address,
    rp.province_name AS residence_province,
    p.residence_city,
    p.residence_district,
    p.residence_address,
    ht.type_name AS household_type,
    p.monthly_income,
    p.housing_area,
    p.collector_id,
    p.collection_date,
    p.data_source,
    p.is_verified
FROM population p
LEFT JOIN dict_ethnicity e ON p.ethnicity_id = e.id
LEFT JOIN dict_education ed ON p.education_id = ed.id
LEFT JOIN dict_marital_status ms ON p.marital_status_id = ms.id
LEFT JOIN dict_province hp ON p.household_province_id = hp.id
LEFT JOIN dict_province rp ON p.residence_province_id = rp.id
LEFT JOIN dict_household_type ht ON p.household_type_id = ht.id
WHERE p.is_active = TRUE;

-- 年龄结构统计视图
CREATE OR REPLACE VIEW v_age_structure AS
SELECT
    CASE
        WHEN YEAR(CURDATE()) - YEAR(birth_date) < 15 THEN '0-14岁'
        WHEN YEAR(CURDATE()) - YEAR(birth_date) BETWEEN 15 AND 64 THEN '15-64岁'
        ELSE '65岁以上'
    END AS age_group,
    gender,
    COUNT(*) AS population_count
FROM population
WHERE is_active = TRUE
GROUP BY age_group, gender;

-- 教育程度统计视图
CREATE OR REPLACE VIEW v_education_statistics AS
SELECT
    ed.education_level,
    ed.level_order,
    COUNT(*) AS population_count,
    ROUND(COUNT(*) * 100.0 / (SELECT COUNT(*) FROM population WHERE is_active = TRUE), 2) AS percentage
FROM population p
LEFT JOIN dict_education ed ON p.education_id = ed.id
WHERE p.is_active = TRUE
GROUP BY ed.id, ed.education_level, ed.level_order
ORDER BY ed.level_order;

-- 省份人口分布统计视图
CREATE OR REPLACE VIEW v_province_statistics AS
SELECT
    prov.province_name,
    COUNT(*) AS population_count,
    COUNT(CASE WHEN p.gender = '男' THEN 1 END) AS male_count,
    COUNT(CASE WHEN p.gender = '女' THEN 1 END) AS female_count,
    ROUND(COUNT(CASE WHEN p.gender = '男' THEN 1 END) * 100.0 /
          NULLIF(COUNT(CASE WHEN p.gender = '女' THEN 1 END), 0), 2) AS sex_ratio
FROM population p
LEFT JOIN dict_province prov ON p.household_province_id = prov.id
WHERE p.is_active = TRUE
GROUP BY prov.id, prov.province_name
ORDER BY population_count DESC;

-- 数据采集员排名视图
CREATE OR REPLACE VIEW v_collector_ranking AS
SELECT
    collector_id,
    COUNT(*) AS collected_count,
    COUNT(CASE WHEN data_source = '手工录入' THEN 1 END) AS manual_count,
    COUNT(CASE WHEN data_source = '批量导入' THEN 1 END) AS batch_count,
    MAX(collection_date) AS last_collection_date
FROM population
WHERE is_active = TRUE
GROUP BY collector_id
ORDER BY collected_count DESC;

-- 民族分布统计视图
CREATE OR REPLACE VIEW v_ethnicity_statistics AS
SELECT
    e.ethnicity_name,
    COUNT(*) AS population_count,
    ROUND(COUNT(*) * 100.0 / (SELECT COUNT(*) FROM population WHERE is_active = TRUE), 2) AS percentage
FROM population p
LEFT JOIN dict_ethnicity e ON p.ethnicity_id = e.id
WHERE p.is_active = TRUE
GROUP BY e.id, e.ethnicity_name
ORDER BY population_count DESC;

-- ====================================================================
-- 8. 存储过程和触发器
-- ====================================================================

-- 存储过程：处理死亡登记
DELIMITER //
CREATE PROCEDURE sp_process_death_registration(
    IN p_id_card VARCHAR(18),
    IN p_death_date DATE,
    IN p_death_reason VARCHAR(200),
    IN p_operator VARCHAR(50)
)
BEGIN
    DECLARE v_population_id BIGINT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '处理死亡登记失败';
    END;

    START TRANSACTION;

    -- 检查人口是否存在
    SELECT id INTO v_population_id FROM population WHERE id_card = p_id_card AND is_active = TRUE;

    IF v_population_id IS NOT NULL THEN
        -- 插入死亡归档表
        INSERT INTO population_deceased
        SELECT
            NULL, id_card, name, former_name, gender, birth_date, p_death_date,
            ethnicity_id, marital_status_id, education_id,
            household_province_id, household_city, household_address,
            NOW(), p_operator
        FROM population WHERE id = v_population_id;

        -- 标记人口为无效
        UPDATE population SET is_active = FALSE WHERE id = v_population_id;

        -- 标记死亡登记为已处理
        UPDATE death_registration
        SET is_processed = TRUE, processed_date = NOW()
        WHERE id_card = p_id_card AND is_processed = FALSE;

        COMMIT;
    ELSE
        ROLLBACK;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '未找到该身份证对应的人口记录';
    END IF;
END //
DELIMITER ;

-- 触发器：人口新增时更新采集员统计
DELIMITER //
CREATE TRIGGER tr_population_after_insert
AFTER INSERT ON population
FOR EACH ROW
BEGIN
    INSERT INTO collector_statistics (collector_id, total_collected, manual_input_count, batch_import_count, last_collection_date)
    VALUES (
        NEW.collector_id,
        1,
        CASE WHEN NEW.data_source = '手工录入' THEN 1 ELSE 0 END,
        CASE WHEN NEW.data_source = '批量导入' THEN 1 ELSE 0 END,
        NEW.collection_date
    )
    ON DUPLICATE KEY UPDATE
        total_collected = total_collected + 1,
        manual_input_count = manual_input_count + CASE WHEN NEW.data_source = '手工录入' THEN 1 ELSE 0 END,
        batch_import_count = batch_import_count + CASE WHEN NEW.data_source = '批量导入' THEN 1 ELSE 0 END,
        last_collection_date = GREATEST(last_collection_date, NEW.collection_date);
END //
DELIMITER ;

-- ====================================================================
-- 9. 初始化测试数据
-- ====================================================================

-- 注意：实际应用中会通过Java程序批量生成测试数据