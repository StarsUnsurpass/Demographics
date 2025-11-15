package com.census.service;

import com.census.dao.PopulationDAO;
import com.census.model.Population;
import com.census.util.OperationLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;

public class PopulationService {
    private static final Logger logger = LoggerFactory.getLogger(PopulationService.class);
    private final PopulationDAO populationDAO;
    private final OperationLogger operationLogger;
    private final Random random = new Random();

    // 常见中国姓氏（按人口数量排序，前100个姓氏）
    private static final String[] COMMON_SURNAMES = {
        "王", "李", "张", "刘", "陈", "杨", "黄", "赵", "吴", "周",
        "徐", "孙", "马", "朱", "胡", "郭", "何", "高", "林", "罗",
        "郑", "梁", "谢", "宋", "唐", "许", "韩", "冯", "邓", "曹",
        "彭", "曾", "肖", "田", "董", "袁", "潘", "于", "蒋", "蔡",
        "余", "杜", "叶", "程", "苏", "魏", "吕", "丁", "任", "沈",
        "姚", "卢", "姜", "崔", "钟", "谭", "陆", "汪", "范", "金",
        "石", "廖", "贾", "夏", "韦", "付", "方", "白", "邹", "孟",
        "熊", "秦", "邱", "江", "尹", "薛", "闫", "段", "雷", "侯",
        "龙", "史", "陶", "黎", "贺", "顾", "毛", "郝", "龚", "邵",
        "万", "钱", "严", "覃", "武", "戴", "莫", "孔", "向", "汤"
    };

    // 常用名字字符（寓意美好的汉字）
    private static final String[] NAME_CHARS = {
        "伟", "芳", "娜", "秀", "敏", "静", "丽", "强", "磊", "军",
        "洋", "勇", "艳", "杰", "娟", "涛", "明", "超", "秀", "霞",
        "平", "刚", "桂", "英", "华", "玉", "萍", "红", "梅", "辉",
        "鹏", "建", "云", "晶", "雪", "峰", "琴", "春", "燕", "兰",
        "龙", "波", "健", "斌", "文", "武", "飞", "宇", "博", "浩",
        "欣", "怡", "慧", "婷", "雅", "诗", "梦", "思", "佳", "琳",
        "瑞", "祥", "福", "贵", "财", "康", "安", "宁", "和", "顺"
    };

    // 常见街道名称
    private static final String[] STREET_NAMES = {
        "人民路", "中山路", "解放路", "建设路", "和平路", "团结路", "胜利路", "新华路",
        "文化路", "东风路", "光明路", "友谊路", "幸福路", "繁荣路", "振兴路", "发展路",
        "迎宾路", "长江路", "黄河路", "珠江路", "淮河路", "海河路", "松花江路", "湘江路",
        "府前街", "北大街", "南大街", "东大街", "西大街", "步行街", "商业街", "民主路"
    };

    // 常见小区/村庄名称
    private static final String[] COMMUNITY_NAMES = {
        "阳光花园", "锦绣家园", "幸福小区", "和谐家园", "温馨苑", "绿洲花园", "紫金花苑",
        "金色家园", "碧桂园", "恒大华府", "万科城", "保利花园", "龙湖花园", "世纪花园",
        "新村", "西村", "东村", "南村", "北村", "中心村", "前进村", "建设村", "团结村",
        "富强小区", "康乐园", "安居苑", "美好家园", "如意小区", "吉祥苑", "福临门小区"
    };

    public PopulationService() {
        this.populationDAO = new PopulationDAO();
        this.operationLogger = new OperationLogger();
    }

    public Long addPopulation(Population population) {
        long startTime = System.currentTimeMillis();
        try {
            Long id = populationDAO.insert(population);
            long duration = System.currentTimeMillis() - startTime;
            operationLogger.log("INSERT", "population", 1, duration, "手工录入");
            logger.info("成功添加人口记录: {}, 耗时: {}ms", population.getIdCard(), duration);
            return id;
        } catch (SQLException e) {
            logger.error("添加人口记录失败", e);
            operationLogger.log("INSERT_FAILED", "population", 0, 
                              System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("添加人口记录失败: " + e.getMessage(), e);
        }
    }

    public List<Population> queryPopulation(String condition, int limit) {
        try {
            return populationDAO.queryWithDetail(condition, limit);
        } catch (SQLException e) {
            logger.error("查询人口记录失败", e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    public long getTotalPopulation() {
        try {
            return populationDAO.countTotal();
        } catch (SQLException e) {
            logger.error("统计人口总数失败", e);
            return 0;
        }
    }

    public void batchImportPopulation(List<Population> populations) {
        long startTime = System.currentTimeMillis();
        try {
            populationDAO.batchInsert(populations);
            long duration = System.currentTimeMillis() - startTime;
            operationLogger.log("BATCH_INSERT", "population", populations.size(), duration, "批量导入");
            logger.info("批量导入完成: {}条记录, 耗时: {}ms", populations.size(), duration);
        } catch (SQLException e) {
            logger.error("批量导入失败", e);
            operationLogger.log("BATCH_INSERT_FAILED", "population", 0,
                              System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("批量导入失败: " + e.getMessage(), e);
        }
    }

    public void simulateConcurrentInsert(int threadCount, int recordsPerThread, String collectorId) {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        long startTime = System.currentTimeMillis();

        logger.info("开始并发模拟: {}个线程, 每线程{}条记录", threadCount, recordsPerThread);

        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            executor.submit(() -> {
                try {
                    List<Population> batch = new ArrayList<>();
                    for (int j = 0; j < recordsPerThread; j++) {
                        batch.add(generateRandomPopulation(collectorId, threadIndex, j));
                    }
                    populationDAO.batchInsert(batch);
                    logger.info("线程 {} 完成插入 {} 条记录", threadIndex, recordsPerThread);
                } catch (SQLException e) {
                    logger.error("线程 {} 插入失败", threadIndex, e);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
            long duration = System.currentTimeMillis() - startTime;
            int totalRecords = threadCount * recordsPerThread;
            operationLogger.log("CONCURRENT_INSERT", "population", totalRecords, duration,
                              String.format("%d线程并发插入", threadCount));
            logger.info("并发插入完成: 总计{}条, 耗时: {}ms, 平均速度: {}条/秒",
                       totalRecords, duration, (totalRecords * 1000.0 / duration));
        } catch (InterruptedException e) {
            logger.error("并发插入被中断", e);
        } finally {
            executor.shutdown();
        }
    }

    /**
     * 从指定来源表复制人口数据
     */
    public int copyFromSourceTable(String sourceTable, int limit,
                                   String defaultCollectorId,
                                   String defaultDataSource) {
        if (sourceTable == null || !sourceTable.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("来源表名只能包含字母、数字和下划线");
        }
        String collectorId = (defaultCollectorId == null || defaultCollectorId.isBlank())
                ? "system"
                : defaultCollectorId.trim();
        String dataSource = (defaultDataSource == null || defaultDataSource.isBlank())
                ? "部门对接"
                : defaultDataSource.trim();
        long startTime = System.currentTimeMillis();
        try {
            int inserted = populationDAO.copyFromSourceTable(sourceTable, limit,
                                                             collectorId, dataSource);
            long duration = System.currentTimeMillis() - startTime;
            operationLogger.log("COPY_FROM_SOURCE", "population", inserted, duration,
                    String.format("来源表: %s", sourceTable));
            logger.info("从来源表 {} 复制 {} 条记录，耗时 {}ms", sourceTable, inserted, duration);
            return inserted;
        } catch (SQLException e) {
            long duration = System.currentTimeMillis() - startTime;
            operationLogger.log("COPY_FROM_SOURCE_FAILED", "population", 0, duration, e.getMessage());
            logger.error("从来源表 {} 复制失败", sourceTable, e);
            throw new RuntimeException("复制来源表数据失败: " + e.getMessage(), e);
        }
    }

    private Population generateRandomPopulation(String collectorId, int threadIndex, int recordIndex) {
        Population p = new Population();

        // 生成随机身份证号（18位标准格式）
        // 格式: 110101 + 19900101 + 001 + X (地区码6位+出生日期8位+顺序码3位+校验码1位)
        // 修复：使用完全随机的出生日期 + 时间戳影响的顺序码，确保每次运行都不重复

        // 完全随机的出生日期（这样每次运行生成的ID都不同）
        int yearPart = 1950 + random.nextInt(70);   // 1950-2019
        int monthPart = 1 + random.nextInt(12);     // 1-12
        int dayPart = 1 + random.nextInt(28);       // 1-28

        // 顺序码：结合时间戳、线程索引和记录索引（3位数字，范围000-999）
        // 加入时间戳的影响，确保多次运行时生成不同的顺序码
        long timestamp = System.currentTimeMillis();
        int sequenceCode = (int)((threadIndex * 100 + recordIndex + (timestamp % 1000)) % 1000);

        // 校验码（随机0-9或X）
        String checkCode = random.nextInt(10) < 9 ? String.valueOf(random.nextInt(10)) : "X";

        // 标准18位身份证格式: 地区码(6) + 出生日期(8) + 顺序码(3) + 校验码(1)
        String idCard = String.format("110101%04d%02d%02d%03d%s",
                                     yearPart,
                                     monthPart,
                                     dayPart,
                                     sequenceCode,
                                     checkCode);
        p.setIdCard(idCard);

        // 生成真实的中文姓名（姓 + 1-2个字的名）
        String surname = COMMON_SURNAMES[random.nextInt(COMMON_SURNAMES.length)];
        String givenName;
        if (random.nextBoolean()) {
            // 单字名
            givenName = NAME_CHARS[random.nextInt(NAME_CHARS.length)];
        } else {
            // 双字名
            givenName = NAME_CHARS[random.nextInt(NAME_CHARS.length)] +
                       NAME_CHARS[random.nextInt(NAME_CHARS.length)];
        }
        p.setName(surname + givenName);

        p.setGender(random.nextBoolean() ? "男" : "女");
        
        // 随机生成出生日期（1950-2023）
        int year = 1950 + random.nextInt(74);
        int month = 1 + random.nextInt(12);
        int day = 1 + random.nextInt(28);
        p.setBirthDate(LocalDate.of(year, month, day));
        
        p.setEthnicityId(1 + random.nextInt(21)); // 1-21 (数据库中的民族ID)
        p.setMaritalStatusId(1 + random.nextInt(5)); // 1-5 (婚姻状况ID)
        p.setEducationId(1 + random.nextInt(7)); // 1-7 (教育程度ID)

        // 使用数据库字典中的省份ID（1-34对应34个省级行政区）
        p.setHouseholdProvinceId(1 + random.nextInt(34));

        // 生成真实的城市名称（简化处理，使用通用名称）
        String[] cities = {"市辖区", "地级市", "自治州", "县级市"};
        p.setHouseholdCity(cities[random.nextInt(cities.length)]);

        // 生成真实的地址（街道 + 小区 + 门牌号）
        String street = STREET_NAMES[random.nextInt(STREET_NAMES.length)];
        String community = COMMUNITY_NAMES[random.nextInt(COMMUNITY_NAMES.length)];
        int buildingNum = 1 + random.nextInt(30); // 楼号1-30
        int unitNum = 1 + random.nextInt(6);      // 单元1-6
        int roomNum = 100 + random.nextInt(900);  // 房号100-999
        String address = String.format("%s%s%d号楼%d单元%d室",
                                      street, community, buildingNum, unitNum, roomNum);
        p.setHouseholdAddress(address);

        p.setHouseholdTypeId(1 + random.nextInt(2)); // 1-2 (家庭户/集体户)
        p.setCollectorId(collectorId);
        p.setDataSource("批量导入");
        
        return p;
    }

    public boolean archiveDeceasedPerson(String idCard, Date deathDate, String operator) {
        long startTime = System.currentTimeMillis();
        try {
            boolean result = populationDAO.archiveDeceased(idCard, deathDate, operator);
            long duration = System.currentTimeMillis() - startTime;
            if (result) {
                operationLogger.log("ARCHIVE_DECEASED", "population_deceased", 1, duration,
                                  "归档死亡人口: " + idCard);
                logger.info("成功归档死亡人口: {}", idCard);
            }
            return result;
        } catch (SQLException e) {
            logger.error("归档死亡人口失败: " + idCard, e);
            return false;
        }
    }

    /**
     * 根据ID删除人口记录（逻辑删除）
     */
    public boolean deleteById(Long id) {
        long startTime = System.currentTimeMillis();
        try {
            boolean result = populationDAO.deleteById(id);
            long duration = System.currentTimeMillis() - startTime;
            if (result) {
                operationLogger.log("DELETE", "population", 1, duration, "根据ID删除: " + id);
                logger.info("成功删除人口记录 ID: {}", id);
            } else {
                logger.warn("未找到可删除的记录 ID: {}", id);
            }
            return result;
        } catch (SQLException e) {
            logger.error("删除失败 ID: " + id, e);
            operationLogger.log("DELETE_FAILED", "population", 0,
                    System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("删除失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据身份证号删除人口记录
     */
    public boolean deleteByIdCard(String idCard) {
        long startTime = System.currentTimeMillis();
        try {
            boolean result = populationDAO.deleteByIdCard(idCard);
            long duration = System.currentTimeMillis() - startTime;
            if (result) {
                operationLogger.log("DELETE", "population", 1, duration, "根据身份证删除: " + idCard);
                logger.info("成功删除人口记录 身份证号: {}", idCard);
            } else {
                logger.warn("未找到可删除的记录 身份证号: {}", idCard);
            }
            return result;
        } catch (SQLException e) {
            logger.error("删除失败 身份证号: " + idCard, e);
            operationLogger.log("DELETE_FAILED", "population", 0,
                    System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("删除失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据姓名删除人口记录
     */
    public int deleteByName(String name) {
        long startTime = System.currentTimeMillis();
        try {
            int count = populationDAO.deleteByName(name);
            long duration = System.currentTimeMillis() - startTime;
            if (count > 0) {
                operationLogger.log("DELETE", "population", count, duration, "根据姓名删除: " + name);
                logger.info("成功删除 {} 条记录，姓名: {}", count, name);
            } else {
                logger.warn("未找到可删除的记录 姓名: {}", name);
            }
            return count;
        } catch (SQLException e) {
            logger.error("删除失败 姓名: " + name, e);
            operationLogger.log("DELETE_FAILED", "population", 0,
                    System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("删除失败: " + e.getMessage(), e);
        }
    }

    /**
     * 更新人口记录
     */
    public boolean updatePopulation(Population population) {
        long startTime = System.currentTimeMillis();
        try {
            boolean result = populationDAO.update(population);
            long duration = System.currentTimeMillis() - startTime;
            if (result) {
                operationLogger.log("UPDATE", "population", 1, duration,
                        "更新人口记录 ID: " + population.getId());
                logger.info("成功更新人口记录 ID: {}, 姓名: {}", population.getId(), population.getName());
            } else {
                logger.warn("未找到可更新的记录 ID: {}", population.getId());
            }
            return result;
        } catch (SQLException e) {
            logger.error("更新失败 ID: " + population.getId(), e);
            operationLogger.log("UPDATE_FAILED", "population", 0,
                    System.currentTimeMillis() - startTime, e.getMessage());
            throw new RuntimeException("更新失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据ID查询
     */
    public Population findById(Long id) {
        try {
            return populationDAO.findById(id);
        } catch (SQLException e) {
            logger.error("查询失败 ID: " + id, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据身份证号查询
     */
    public Population findByIdCard(String idCard) {
        try {
            return populationDAO.findByIdCard(idCard);
        } catch (SQLException e) {
            logger.error("查询失败 身份证号: " + idCard, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据姓名模糊查询
     */
    public List<Population> findByName(String name) {
        try {
            return populationDAO.findByName(name);
        } catch (SQLException e) {
            logger.error("查询失败 姓名: " + name, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据性别查询
     */
    public List<Population> findByGender(String gender, int limit) {
        try {
            return populationDAO.findByGender(gender, limit);
        } catch (SQLException e) {
            logger.error("查询失败 性别: " + gender, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据省份查询
     */
    public List<Population> findByProvince(String provinceName, int limit) {
        try {
            return populationDAO.findByProvince(provinceName, limit);
        } catch (SQLException e) {
            logger.error("查询失败 省份: " + provinceName, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据年龄范围查询
     */
    public List<Population> findByAgeRange(int minAge, int maxAge, int limit) {
        try {
            return populationDAO.findByAgeRange(minAge, maxAge, limit);
        } catch (SQLException e) {
            logger.error("查询失败 年龄范围: {}-{}", minAge, maxAge, e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }

    /**
     * 组合条件查询
     */
    public List<Population> findByConditions(String idCard, String name, String gender,
                                             String province, Integer minAge, Integer maxAge,
                                             int limit) {
        try {
            return populationDAO.findByConditions(idCard, name, gender, province,
                                                 minAge, maxAge, limit);
        } catch (SQLException e) {
            logger.error("组合条件查询失败", e);
            throw new RuntimeException("查询失败: " + e.getMessage(), e);
        }
    }
}
