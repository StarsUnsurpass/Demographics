package com.census.ui;

import com.census.dao.DictionaryDAO;
import com.census.dao.StatisticsDAO;
import com.census.model.DictItem;
import com.census.model.Population;
import com.census.service.PopulationService;
import com.census.util.DatabaseConnectionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Swing图形界面 - 实现实验A要求的六大功能标签页。
 */
public class MainApplication extends JFrame {
    private static final Logger logger = LoggerFactory.getLogger(MainApplication.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PopulationService populationService = new PopulationService();
    private final DictionaryDAO dictionaryDAO = new DictionaryDAO();
    private final StatisticsDAO statisticsDAO = new StatisticsDAO();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private static boolean externalFontsRegistered = false;

    private List<DictItem> ethnicityList = Collections.emptyList();
    private List<DictItem> educationList = Collections.emptyList();
    private List<DictItem> maritalList = Collections.emptyList();
    private List<DictItem> householdTypeList = Collections.emptyList();
    private List<DictItem> provinceList = Collections.emptyList();

    // 人口录入表单组件
    private JTextField idCardField;
    private JTextField nameField;
    private JTextField formerNameField;
    private JComboBox<String> genderCombo;
    private JTextField birthDateField;
    private JComboBox<DictItem> ethnicityCombo;
    private JComboBox<DictItem> maritalCombo;
    private JComboBox<DictItem> educationCombo;
    private JComboBox<DictItem> householdProvinceCombo;
    private JTextField householdCityField;
    private JTextField householdDistrictField;
    private JTextField householdAddressField;
    private JComboBox<DictItem> residenceProvinceCombo;
    private JTextField residenceCityField;
    private JTextField residenceDistrictField;
    private JTextField residenceAddressField;
    private JComboBox<DictItem> householdTypeCombo;
    private JTextField monthlyIncomeField;
    private JTextField housingAreaField;
    private JTextField collectorIdField;
    private JComboBox<String> dataSourceCombo;

    // 共享组件
    private JTextArea logArea;
    private JTextArea statisticsArea;
    private DefaultTableModel queryTableModel;

    public MainApplication() {
        super("大规模人口普查系统");
        initLookAndFeel();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1600, 1000);
        setLocationRelativeTo(null);

        loadDictionaryData();
        initComponents();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                executor.shutdownNow();
                DatabaseConnectionManager.shutdown();
            }
        });
    }

    private void initLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        setGlobalFont(resolvePreferredFont());
    }

    private Font resolvePreferredFont() {
        registerExternalFonts();
        String[] candidates = {
                "Microsoft YaHei", "WenQuanYi Zen Hei", "WenQuanYi Micro Hei",
                "Noto Sans CJK SC", "Source Han Sans SC", "PingFang SC",
                "SimSun", "SimHei", "Arial Unicode MS", "SansSerif"
        };
        Set<String> available = new HashSet<>(List.of(GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames()));
        for (String name : candidates) {
            if (available.contains(name)) {
                logger.info("使用字体: {}", name);
                return new Font(name, Font.PLAIN, 16);
            }
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 16);
    }

    private void registerExternalFonts() {
        if (externalFontsRegistered) {
            return;
        }
        externalFontsRegistered = true;
        String[] fontPaths = {
                "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
                "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
                "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
                "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
                "/usr/share/fonts/truetype/noto/NotoSansSC-Regular.otf",
                "/mnt/c/Windows/Fonts/msyh.ttc",
                "/mnt/c/Windows/Fonts/msyh.ttf",
                "/mnt/c/Windows/Fonts/simhei.ttf",
                "/mnt/c/Windows/Fonts/simsun.ttc"
        };
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String path : fontPaths) {
            try {
                if (Files.isReadable(Paths.get(path))) {
                    Font font = Font.createFont(Font.TRUETYPE_FONT, new File(path));
                    ge.registerFont(font);
                    logger.info("注册外部字体: {}", path);
                }
            } catch (FontFormatException | IOException e) {
                logger.debug("无法注册字体 {}: {}", path, e.getMessage());
            }
        }
    }

    private void setGlobalFont(Font font) {
        Enumeration<?> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof Font) {
                UIManager.put(key, font);
            }
        }
    }

    private void loadDictionaryData() {
        try {
            ethnicityList = dictionaryDAO.getEthnicityList();
            educationList = dictionaryDAO.getEducationList();
            maritalList = dictionaryDAO.getMaritalStatusList();
            householdTypeList = dictionaryDAO.getHouseholdTypeList();
            provinceList = dictionaryDAO.getProvinceList();
        } catch (SQLException e) {
            logger.error("加载字典数据失败", e);
            JOptionPane.showMessageDialog(this,
                    "无法从数据库加载字典数据: " + e.getMessage(),
                    "数据库错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void initComponents() {
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 15));

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("人口录入", createManualEntryPanel());
        tabbedPane.addTab("批量导入/并发", createBatchPanel());
        tabbedPane.addTab("数据查询", createQueryPanel());
        tabbedPane.addTab("统计分析", createStatisticsPanel());
        tabbedPane.addTab("死亡归档", createDeathPanel());
        tabbedPane.addTab("系统日志", createLogPanel());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(tabbedPane, BorderLayout.CENTER);

        appendLog("系统初始化完成，已连接数据库字典: 民族 " + ethnicityList.size() + " , 省份 " + provinceList.size());
    }

    private JPanel createManualEntryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0;

        Dimension fieldSize = new Dimension(260, 35);

        idCardField = createTextField(fieldSize);
        nameField = createTextField(fieldSize);
        formerNameField = createTextField(fieldSize);
        genderCombo = new JComboBox<>(new String[]{"男", "女"});
        genderCombo.setPreferredSize(fieldSize);
        birthDateField = createTextField(fieldSize);
        birthDateField.setText(LocalDate.now().minusYears(25).toString());

        ethnicityCombo = createRequiredDictCombo(ethnicityList);
        maritalCombo = createRequiredDictCombo(maritalList);
        educationCombo = createRequiredDictCombo(educationList);
        householdProvinceCombo = createRequiredDictCombo(provinceList);
        residenceProvinceCombo = createOptionalDictCombo(provinceList);
        householdTypeCombo = createRequiredDictCombo(householdTypeList);

        householdCityField = createTextField(fieldSize);
        householdDistrictField = createTextField(fieldSize);
        householdAddressField = createTextField(new Dimension(400, 35));
        residenceCityField = createTextField(fieldSize);
        residenceDistrictField = createTextField(fieldSize);
        residenceAddressField = createTextField(new Dimension(400, 35));
        monthlyIncomeField = createTextField(fieldSize);
        housingAreaField = createTextField(fieldSize);
        collectorIdField = createTextField(fieldSize);
        dataSourceCombo = new JComboBox<>(new String[]{"手工录入", "批量导入", "部门对接", "自主填报"});
        dataSourceCombo.setPreferredSize(fieldSize);

        int row = 0;
        addLabeledField(formPanel, gbc, row++, "身份证号*", idCardField);
        addLabeledField(formPanel, gbc, row++, "姓名*", nameField);
        addLabeledField(formPanel, gbc, row++, "曾用名", formerNameField);
        addLabeledField(formPanel, gbc, row++, "性别*", genderCombo);
        addLabeledField(formPanel, gbc, row++, "出生日期(yyyy-MM-dd)*", birthDateField);
        addLabeledField(formPanel, gbc, row++, "民族*", ethnicityCombo);
        addLabeledField(formPanel, gbc, row++, "婚姻状况*", maritalCombo);
        addLabeledField(formPanel, gbc, row++, "受教育程度*", educationCombo);
        addLabeledField(formPanel, gbc, row++, "户籍省份*", householdProvinceCombo);
        addLabeledField(formPanel, gbc, row++, "户籍城市", householdCityField);
        addLabeledField(formPanel, gbc, row++, "户籍区县", householdDistrictField);
        addLabeledField(formPanel, gbc, row++, "户籍地址", householdAddressField);
        addLabeledField(formPanel, gbc, row++, "现居省份", residenceProvinceCombo);
        addLabeledField(formPanel, gbc, row++, "现居城市", residenceCityField);
        addLabeledField(formPanel, gbc, row++, "现居区县", residenceDistrictField);
        addLabeledField(formPanel, gbc, row++, "现居地址", residenceAddressField);
        addLabeledField(formPanel, gbc, row++, "户口登记类型*", householdTypeCombo);
        addLabeledField(formPanel, gbc, row++, "月收入(元)", monthlyIncomeField);
        addLabeledField(formPanel, gbc, row++, "住房面积(㎡)", housingAreaField);
        addLabeledField(formPanel, gbc, row++, "采集员学号*", collectorIdField);
        addLabeledField(formPanel, gbc, row++, "数据来源*", dataSourceCombo);

        JButton submitButton = createPrimaryButton("提交录入", 180, 45);
        submitButton.addActionListener(e -> onSubmitPopulation());
        JButton resetButton = createPrimaryButton("清空表单", 160, 45);
        resetButton.addActionListener(e -> clearManualForm());

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        buttonPanel.add(submitButton);
        buttonPanel.add(resetButton);

        panel.add(new JScrollPane(formPanel), BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createBatchPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel configPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JSpinner threadSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 64, 1));
        JSpinner recordsSpinner = new JSpinner(new SpinnerNumberModel(100, 10, 10000, 10));
        JTextField batchCollectorField = createTextField(new Dimension(200, 35));
        batchCollectorField.setText("collector-001");

        int row = 0;
        addLabeledField(configPanel, gbc, row++, "线程数量", threadSpinner);
        addLabeledField(configPanel, gbc, row++, "每线程记录数", recordsSpinner);
        addLabeledField(configPanel, gbc, row++, "采集员学号", batchCollectorField);

        JButton simulateButton = createPrimaryButton("开始并发模拟", 200, 45);
        simulateButton.addActionListener(e -> {
            String collectorId = batchCollectorField.getText().trim();
            if (collectorId.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请填写采集员学号", "输入不完整", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int threads = (int) threadSpinner.getValue();
            int records = (int) recordsSpinner.getValue();
            runAsync("并发模拟", () -> populationService.simulateConcurrentInsert(threads, records, collectorId),
                    unused -> JOptionPane.showMessageDialog(this,
                            "并发插入任务已完成", "信息", JOptionPane.INFORMATION_MESSAGE));
        });

        // 来源表复制
        JTextField sourceTableField = createTextField(new Dimension(200, 35));
        sourceTableField.setText("population_import");
        JSpinner copyLimitSpinner = new JSpinner(new SpinnerNumberModel(100, 0, 100000, 50));
        JTextField copyCollectorField = createTextField(new Dimension(200, 35));
        copyCollectorField.setText("collector-001");
        JTextField copyDataSourceField = createTextField(new Dimension(200, 35));
        copyDataSourceField.setText("部门对接");

        addLabeledField(configPanel, gbc, row++, "来源表名称", sourceTableField);
        addLabeledField(configPanel, gbc, row++, "复制条数(0表示全部)", copyLimitSpinner);
        addLabeledField(configPanel, gbc, row++, "缺省采集员", copyCollectorField);
        addLabeledField(configPanel, gbc, row++, "缺省数据来源", copyDataSourceField);

        JButton copyButton = createPrimaryButton("复制来源表数据", 220, 45);
        copyButton.addActionListener(e -> {
            String tableName = sourceTableField.getText().trim();
            int limit = (int) copyLimitSpinner.getValue();
            String collector = copyCollectorField.getText().trim();
            String dataSource = copyDataSourceField.getText().trim();
            runAsync("来源表复制", () -> {
                int inserted = populationService.copyFromSourceTable(tableName, limit, collector, dataSource);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                        "成功复制 " + inserted + " 条记录", "复制完成", JOptionPane.INFORMATION_MESSAGE));
            }, null);
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        buttonPanel.add(simulateButton);
        buttonPanel.add(copyButton);

        panel.add(configPanel, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createQueryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel filterPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idCardFilter = createTextField(new Dimension(220, 35));
        JTextField nameFilter = createTextField(new Dimension(220, 35));
        JComboBox<String> genderFilter = new JComboBox<>(new String[]{"", "男", "女"});
        JComboBox<DictItem> provinceFilter = createOptionalDictCombo(provinceList);
        JTextField minAgeField = createTextField(new Dimension(120, 35));
        JTextField maxAgeField = createTextField(new Dimension(120, 35));
        JSpinner limitSpinner = new JSpinner(new SpinnerNumberModel(200, 10, 2000, 10));
        JLabel totalLabel = new JLabel("当前有效人口：--");

        int row = 0;
        addLabeledField(filterPanel, gbc, row++, "身份证号", idCardFilter);
        addLabeledField(filterPanel, gbc, row++, "姓名", nameFilter);
        addLabeledField(filterPanel, gbc, row++, "性别", genderFilter);
        addLabeledField(filterPanel, gbc, row++, "户籍省份", provinceFilter);
        addLabeledField(filterPanel, gbc, row++, "最小年龄", minAgeField);
        addLabeledField(filterPanel, gbc, row++, "最大年龄", maxAgeField);
        addLabeledField(filterPanel, gbc, row++, "返回条数", limitSpinner);

        JButton queryButton = createPrimaryButton("执行查询", 160, 45);
        queryButton.addActionListener(e -> runAsync("人口查询", () -> {
            DictItem provinceItem = (DictItem) provinceFilter.getSelectedItem();
            String province = (provinceItem != null && provinceItem.getId() != null) ? provinceItem.getName() : null;
            List<Population> result = populationService.findByConditions(
                    blankToNull(idCardFilter.getText()),
                    blankToNull(nameFilter.getText()),
                    blankToNull((String) genderFilter.getSelectedItem()),
                    province,
                    parseInteger(minAgeField.getText()),
                    parseInteger(maxAgeField.getText()),
                    (int) limitSpinner.getValue());
            return result;
        }, this::updateQueryTable));

        JButton refreshTotalButton = createPrimaryButton("刷新总量", 140, 40);
        refreshTotalButton.addActionListener(e -> runAsync("总量统计",
                () -> populationService.getTotalPopulation(),
                (Long total) -> totalLabel.setText("当前有效人口：" + total)));

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 5));
        actionPanel.add(queryButton);
        actionPanel.add(refreshTotalButton);
        actionPanel.add(totalLabel);

        queryTableModel = new DefaultTableModel(new Object[]{
                "ID", "身份证号", "姓名", "性别", "年龄", "民族", "学历", "户籍省", "采集员", "数据来源"
        }, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
        JTable table = new JTable(queryTableModel);
        table.setRowHeight(30);
        JScrollPane tableScroll = new JScrollPane(table);

        panel.add(new JScrollPane(filterPanel), BorderLayout.WEST);
        panel.add(tableScroll, BorderLayout.CENTER);
        panel.add(actionPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createStatisticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));

        JButton basicButton = createPrimaryButton("基础统计", 160, 45);
        basicButton.addActionListener(e -> runAsync("基础统计", () -> {
                    try {
                        return statisticsDAO.getBasicStatistics();
                    } catch (SQLException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                stats -> statisticsArea.setText(formatBasicStats(stats))));

        JButton ageButton = createPrimaryButton("年龄结构", 160, 45);
        ageButton.addActionListener(e -> runAsync("年龄结构统计", () -> {
                    try {
                        return statisticsDAO.getAgeGroupStatistics();
                    } catch (SQLException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                data -> statisticsArea.setText(formatMapResult("年龄结构", data))));

        JButton eduButton = createPrimaryButton("教育分布", 160, 45);
        eduButton.addActionListener(e -> runAsync("教育分布统计", () -> {
                    try {
                        return statisticsDAO.getEducationStatistics();
                    } catch (SQLException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                data -> statisticsArea.setText(formatMapResult("教育分布", data))));

        JButton provinceButton = createPrimaryButton("省份TOP10", 160, 45);
        provinceButton.addActionListener(e -> runAsync("省份统计", () -> {
                    try {
                        return statisticsDAO.getProvinceStatistics();
                    } catch (SQLException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                data -> statisticsArea.setText(formatMapResult("省份TOP10", data))));

        JButton collectorButton = createPrimaryButton("采集员排名", 160, 45);
        collectorButton.addActionListener(e -> runAsync("采集员排名", () -> {
                    try {
                        return statisticsDAO.getCollectorRanking();
                    } catch (SQLException ex) {
                        throw new RuntimeException(ex);
                    }
                },
                data -> statisticsArea.setText(formatMapResult("采集员排名", data))));

        buttonPanel.add(basicButton);
        buttonPanel.add(ageButton);
        buttonPanel.add(eduButton);
        buttonPanel.add(provinceButton);
        buttonPanel.add(collectorButton);

        statisticsArea = new JTextArea();
        statisticsArea.setEditable(false);
        statisticsArea.setLineWrap(true);
        statisticsArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 15));

        panel.add(buttonPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(statisticsArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createDeathPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 15, 10, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField idCard = createTextField(new Dimension(280, 35));
        JTextField deathDate = createTextField(new Dimension(280, 35));
        deathDate.setText(LocalDate.now().toString());
        JTextField operatorField = createTextField(new Dimension(280, 35));
        operatorField.setText("system");

        int row = 0;
        addLabeledField(panel, gbc, row++, "死亡人员身份证号", idCard);
        addLabeledField(panel, gbc, row++, "死亡日期(yyyy-MM-dd)", deathDate);
        addLabeledField(panel, gbc, row++, "登记人/操作人", operatorField);

        JButton archiveButton = createPrimaryButton("归档死亡人口", 200, 45);
        archiveButton.addActionListener(e -> {
            String idCardValue = idCard.getText().trim();
            String deathDateValue = deathDate.getText().trim();
            if (idCardValue.isEmpty() || deathDateValue.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请完整填写身份证号和死亡日期", "输入不完整", JOptionPane.WARNING_MESSAGE);
                return;
            }
            runAsync("死亡归档", () -> {
                Date sqlDate = Date.valueOf(LocalDate.parse(deathDateValue));
                boolean success = populationService.archiveDeceasedPerson(idCardValue, sqlDate, operatorField.getText().trim());
                if (success) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                            "归档成功", "提示", JOptionPane.INFORMATION_MESSAGE));
                } else {
                    throw new RuntimeException("归档失败，请检查日志");
                }
            }, null);
        });

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        panel.add(archiveButton, gbc);
        return panel;
    }

    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JButton clearButton = createPrimaryButton("清空日志", 140, 40);
        clearButton.addActionListener(e -> logArea.setText(""));
        JButton poolButton = createPrimaryButton("查看连接池状态", 200, 40);
        poolButton.addActionListener(e -> appendLog(DatabaseConnectionManager.getPoolStatus()));

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        actionPanel.add(clearButton);
        actionPanel.add(poolButton);

        panel.add(actionPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        return panel;
    }

    private void onSubmitPopulation() {
        try {
            Population population = buildPopulationFromForm();
            runAsync("手工录入", () -> populationService.addPopulation(population),
                    (Long id) -> {
                        JOptionPane.showMessageDialog(this, "录入成功", "提示", JOptionPane.INFORMATION_MESSAGE);
                        clearManualForm();
                    });
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "输入错误", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Population buildPopulationFromForm() {
        String idCard = requireText(idCardField.getText(), "身份证号");
        if (idCard.length() != 18) {
            throw new IllegalArgumentException("身份证号必须是18位");
        }
        String name = requireText(nameField.getText(), "姓名");
        String gender = (String) genderCombo.getSelectedItem();
        LocalDate birthDate = parseDate(birthDateField.getText(), "出生日期");

        DictItem ethnicity = getSelectedDictItem(ethnicityCombo, "民族");
        DictItem marital = getSelectedDictItem(maritalCombo, "婚姻状况");
        DictItem education = getSelectedDictItem(educationCombo, "教育程度");
        DictItem householdProvince = getSelectedDictItem(householdProvinceCombo, "户籍省份");
        DictItem householdType = getSelectedDictItem(householdTypeCombo, "户口登记类型");

        Population population = new Population();
        population.setIdCard(idCard);
        population.setName(name);
        population.setFormerName(blankToNull(formerNameField.getText()));
        population.setGender(gender);
        population.setBirthDate(birthDate);
        population.setEthnicityId(ethnicity.getId());
        population.setMaritalStatusId(marital.getId());
        population.setEducationId(education.getId());
        population.setHouseholdProvinceId(householdProvince.getId());
        population.setHouseholdCity(blankToNull(householdCityField.getText()));
        population.setHouseholdDistrict(blankToNull(householdDistrictField.getText()));
        population.setHouseholdAddress(blankToNull(householdAddressField.getText()));

        DictItem residenceProvince = (DictItem) residenceProvinceCombo.getSelectedItem();
        if (residenceProvince != null && residenceProvince.getId() != null) {
            population.setResidenceProvinceId(residenceProvince.getId());
        }
        population.setResidenceCity(blankToNull(residenceCityField.getText()));
        population.setResidenceDistrict(blankToNull(residenceDistrictField.getText()));
        population.setResidenceAddress(blankToNull(residenceAddressField.getText()));

        population.setHouseholdTypeId(householdType.getId());

        BigDecimal income = parseBigDecimal(monthlyIncomeField.getText());
        BigDecimal housingArea = parseBigDecimal(housingAreaField.getText());
        population.setMonthlyIncome(income);
        population.setHousingArea(housingArea);

        String collectorId = requireText(collectorIdField.getText(), "采集员学号");
        population.setCollectorId(collectorId);
        population.setDataSource((String) dataSourceCombo.getSelectedItem());
        return population;
    }

    private void clearManualForm() {
        idCardField.setText("");
        nameField.setText("");
        formerNameField.setText("");
        genderCombo.setSelectedIndex(0);
        birthDateField.setText(LocalDate.now().minusYears(25).toString());
        ethnicityCombo.setSelectedIndex(0);
        maritalCombo.setSelectedIndex(0);
        educationCombo.setSelectedIndex(0);
        householdProvinceCombo.setSelectedIndex(0);
        householdCityField.setText("");
        householdDistrictField.setText("");
        householdAddressField.setText("");
        residenceProvinceCombo.setSelectedIndex(0);
        residenceCityField.setText("");
        residenceDistrictField.setText("");
        residenceAddressField.setText("");
        householdTypeCombo.setSelectedIndex(0);
        monthlyIncomeField.setText("");
        housingAreaField.setText("");
        collectorIdField.setText("");
        dataSourceCombo.setSelectedIndex(0);
    }

    private void updateQueryTable(List<Population> data) {
        queryTableModel.setRowCount(0);
        if (data == null) {
            return;
        }
        for (Population p : data) {
            queryTableModel.addRow(new Object[]{
                    p.getId(),
                    p.getIdCard(),
                    p.getName(),
                    p.getGender(),
                    p.getAge(),
                    p.getEthnicityName(),
                    p.getEducationLevel(),
                    p.getHouseholdProvinceName(),
                    p.getCollectorId(),
                    p.getDataSource()
            });
        }
    }

    private String formatBasicStats(Map<String, Object> stats) {
        if (stats == null || stats.isEmpty()) {
            return "暂无统计数据";
        }
        return new StringBuilder()
                .append("【基础统计】\n")
                .append("总人口: ").append(stats.getOrDefault("total", 0L)).append('\n')
                .append("男性: ").append(stats.getOrDefault("male", 0L)).append('\n')
                .append("女性: ").append(stats.getOrDefault("female", 0L)).append('\n')
                .append("性别比(男/女): ").append(stats.getOrDefault("sexRatio", 0.0)).append('\n')
                .append("平均年龄: ").append(stats.getOrDefault("avgAge", 0.0)).append('\n')
                .toString();
    }

    private String formatMapResult(String title, Map<String, Long> data) {
        if (data == null || data.isEmpty()) {
            return title + "：暂无数据";
        }
        StringBuilder sb = new StringBuilder("【").append(title).append("】\n");
        data.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> sb.append(entry.getKey()).append(" : ").append(entry.getValue()).append('\n'));
        return sb.toString();
    }

    private JTextField createTextField(Dimension preferredSize) {
        JTextField field = new JTextField();
        field.setPreferredSize(preferredSize);
        field.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        return field;
    }

    private JButton createPrimaryButton(String text, int width, int height) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(width, height));
        button.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        return button;
    }

    private JComboBox<DictItem> createRequiredDictCombo(List<DictItem> source) {
        JComboBox<DictItem> combo = new JComboBox<>(source.toArray(new DictItem[0]));
        combo.setPreferredSize(new Dimension(260, 35));
        return combo;
    }

    private JComboBox<DictItem> createOptionalDictCombo(List<DictItem> source) {
        DefaultComboBoxModel<DictItem> model = new DefaultComboBoxModel<>();
        model.addElement(new DictItem(null, "-- 未选择 --"));
        for (DictItem item : source) {
            model.addElement(item);
        }
        JComboBox<DictItem> combo = new JComboBox<>(model);
        combo.setPreferredSize(new Dimension(260, 35));
        return combo;
    }

    private void addLabeledField(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(component, gbc);
    }

    private void appendLog(String message) {
        String line = String.format("[%s] %s%n", LocalDateTime.now().format(DATE_TIME_FORMATTER), message);
        SwingUtilities.invokeLater(() -> {
            logArea.append(line);
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void runAsync(String taskName, Runnable task, Consumer<Void> onSuccess) {
        executor.submit(() -> {
            appendLog("开始任务: " + taskName);
            try {
                task.run();
                appendLog("任务完成: " + taskName);
                if (onSuccess != null) {
                    SwingUtilities.invokeLater(() -> onSuccess.accept(null));
                }
            } catch (Exception ex) {
                handleError(taskName + "失败", ex);
            }
        });
    }

    private <T> void runAsync(String taskName, Supplier<T> supplier, Consumer<T> onSuccess) {
        executor.submit(() -> {
            appendLog("开始任务: " + taskName);
            try {
                T result = supplier.get();
                appendLog("任务完成: " + taskName);
                if (onSuccess != null) {
                    SwingUtilities.invokeLater(() -> onSuccess.accept(result));
                }
            } catch (Exception ex) {
                handleError(taskName + "失败", ex);
            }
        });
    }

    private void handleError(String message, Exception ex) {
        logger.error(message, ex);
        appendLog(message + " - " + ex.getMessage());
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                message + "\n" + ex.getMessage(),
                "操作失败",
                JOptionPane.ERROR_MESSAGE));
    }

    private String requireText(String input, String fieldName) {
        String value = (input == null) ? "" : input.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return value;
    }

    private String blankToNull(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim();
        return value.isEmpty() ? null : value;
    }

    private LocalDate parseDate(String text, String fieldName) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(fieldName + "格式错误，需为yyyy-MM-dd");
        }
    }

    private Integer parseInteger(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("请输入正确的数字: " + text);
        }
    }

    private BigDecimal parseBigDecimal(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("金额/面积格式不正确: " + text);
        }
    }

    private DictItem getSelectedDictItem(JComboBox<DictItem> comboBox, String fieldName) {
        DictItem item = (DictItem) comboBox.getSelectedItem();
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException("请选择" + fieldName);
        }
        return item;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApplication().setVisible(true));
    }
}
