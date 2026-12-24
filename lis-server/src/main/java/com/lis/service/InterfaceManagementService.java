package com.lis.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.math.BigDecimal;
import java.sql.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class InterfaceManagementService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> SUPPORTED_SYNC_TYPES = new LinkedHashSet<>(Arrays.asList(
            "COMBO", "ITEM", "USER", "DEPT", "PATIENT", "ORDER_COMBO"
    ));

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final Set<Long> runningTasks = ConcurrentHashMap.newKeySet();
    // Temporary marker for patch validation.

    @PostConstruct
    public void ensureSchema() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_datasource (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_name VARCHAR(100) NOT NULL," +
                "db_type VARCHAR(30) DEFAULT 'SQLSERVER'," +
                "host VARCHAR(255)," +
                "port INT," +
                "instance_name VARCHAR(100)," +
                "database_name VARCHAR(100)," +
                "username VARCHAR(100)," +
                "password VARCHAR(255)," +
                "timeout_seconds INT DEFAULT 10," +
                "combo_view_name VARCHAR(150) DEFAULT 'V_HIS_COMBO_PROJECT'," +
                "item_view_name VARCHAR(150) DEFAULT 'V_HIS_ITEM_PROJECT'," +
                "user_view_name VARCHAR(150) DEFAULT 'V_HIS_USER'," +
                "dept_view_name VARCHAR(150) DEFAULT 'V_HIS_DEPT'," +
                "patient_view_name VARCHAR(150) DEFAULT 'V_HIS_PATIENT'," +
                "order_combo_view_name VARCHAR(150) DEFAULT 'V_HIS_COMBO_ORDER'," +
                "organize_id VARCHAR(50)," +
                "order_status_callback_enabled TINYINT DEFAULT 0," +
                "outpatient_status_procedure VARCHAR(150) DEFAULT 'listohis_Updatemzzt'," +
                "inpatient_status_procedure VARCHAR(150) DEFAULT 'listohis_Updatelsyzzt'," +
                "enabled TINYINT DEFAULT 1," +
                "last_test_status VARCHAR(20)," +
                "last_test_message VARCHAR(500)," +
                "last_test_time DATETIME," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        ensureColumn("lis_interface_datasource", "order_combo_view_name",
                "VARCHAR(150) DEFAULT 'V_HIS_COMBO_ORDER'");
        ensureColumn("lis_interface_datasource", "organize_id", "VARCHAR(50) NULL");
        ensureColumn("lis_interface_datasource", "order_status_callback_enabled", "TINYINT DEFAULT 0");
        ensureColumn("lis_interface_datasource", "outpatient_status_procedure",
                "VARCHAR(150) DEFAULT 'listohis_Updatemzzt'");
        ensureColumn("lis_interface_datasource", "inpatient_status_procedure",
                "VARCHAR(150) DEFAULT 'listohis_Updatelsyzzt'");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_combo (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "his_combo_code VARCHAR(100) NOT NULL," +
                "his_combo_name VARCHAR(255)," +
                "amount DECIMAL(12,2) NOT NULL DEFAULT 0," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_combo (source_id, his_combo_code)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        ensureColumn("lis_interface_combo", "amount", "DECIMAL(12,2) NOT NULL DEFAULT 0");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_item (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "his_item_code VARCHAR(100) NOT NULL," +
                "his_item_name VARCHAR(255)," +
                "his_combo_code VARCHAR(100)," +
                "unit VARCHAR(60)," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_item (source_id, his_item_code)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_user (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "his_user_code VARCHAR(100) NOT NULL," +
                "user_account VARCHAR(50)," +
                "his_user_name VARCHAR(150)," +
                "his_dept_code VARCHAR(100)," +
                "his_dept_name VARCHAR(150)," +
                "pinyin_code VARCHAR(50)," +
                "title_code VARCHAR(20)," +
                "workgroup_code VARCHAR(20)," +
                "id_card_no VARCHAR(32)," +
                "doctor_flag TINYINT DEFAULT 0," +
                "operator_flag TINYINT DEFAULT 0," +
                "enabled TINYINT DEFAULT 1," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_user (source_id, his_user_code)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_dept (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "his_dept_code VARCHAR(100) NOT NULL," +
                "his_dept_name VARCHAR(150)," +
                "pinyin_code VARCHAR(50)," +
                "dept_type_code VARCHAR(20)," +
                "dept_type_name VARCHAR(50)," +
                "center_flag TINYINT DEFAULT 0," +
                "enabled TINYINT DEFAULT 1," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_dept (source_id, his_dept_code)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_patient (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "his_patient_id VARCHAR(100) NOT NULL," +
                "patient_name VARCHAR(150)," +
                "patient_sex VARCHAR(20)," +
                "patient_age VARCHAR(30)," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_patient (source_id, his_patient_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_order_combo (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "order_key VARCHAR(255) NOT NULL," +
                "his_order_no VARCHAR(100) NOT NULL," +
                "his_order_item_no VARCHAR(100)," +
                "his_combo_code VARCHAR(100) NOT NULL," +
                "his_combo_name VARCHAR(255)," +
                "lis_combo_id INT," +
                "lis_combo_name VARCHAR(255)," +
                "patient_id VARCHAR(100)," +
                "patient_name VARCHAR(150)," +
                "gender VARCHAR(20)," +
                "age VARCHAR(30)," +
                "age_unit VARCHAR(20)," +
                "visit_type VARCHAR(20)," +
                "visit_no VARCHAR(100)," +
                "outpatient_no VARCHAR(100)," +
                "inpatient_no VARCHAR(100)," +
                "bed_no VARCHAR(50)," +
                "dept_code VARCHAR(100)," +
                "dept_name VARCHAR(150)," +
                "doctor_code VARCHAR(100)," +
                "doctor_name VARCHAR(150)," +
                "specimen_type_code VARCHAR(50)," +
                "specimen_type VARCHAR(100)," +
                "container_type VARCHAR(100)," +
                "urgency TINYINT DEFAULT 0," +
                "amount DECIMAL(12,2) DEFAULT 0," +
                "application_time DATETIME," +
                "source_status VARCHAR(50)," +
                "charge_status VARCHAR(20) DEFAULT '0'," +
                "source_update_time DATETIME," +
                "sync_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "extra_json TEXT," +
                "UNIQUE KEY uk_interface_order_combo (source_id, order_key)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_task (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "task_name VARCHAR(120) NOT NULL," +
                "source_id BIGINT NOT NULL," +
                "sync_type VARCHAR(30) NOT NULL," +
                "cron_expression VARCHAR(120) NOT NULL," +
                "start_time DATETIME," +
                "end_time DATETIME," +
                "enabled TINYINT DEFAULT 1," +
                "timeout_seconds INT DEFAULT 60," +
                "last_run_time DATETIME," +
                "last_status VARCHAR(20)," +
                "last_message VARCHAR(1000)," +
                "last_sync_time DATETIME," +
                "next_run_time DATETIME," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_task_name (task_name)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        ensureColumn("lis_interface_user", "user_account", "VARCHAR(50) NULL");
        ensureColumn("lis_interface_user", "his_dept_name", "VARCHAR(150) NULL");
        ensureColumn("lis_interface_user", "pinyin_code", "VARCHAR(50) NULL");
        ensureColumn("lis_interface_user", "title_code", "VARCHAR(20) NULL");
        ensureColumn("lis_interface_user", "workgroup_code", "VARCHAR(20) NULL");
        ensureColumn("lis_interface_user", "id_card_no", "VARCHAR(32) NULL");
        ensureColumn("lis_interface_user", "doctor_flag", "TINYINT DEFAULT 0");
        ensureColumn("lis_interface_user", "operator_flag", "TINYINT DEFAULT 0");
        ensureColumn("lis_interface_user", "enabled", "TINYINT DEFAULT 1");
        ensureColumn("lis_interface_dept", "pinyin_code", "VARCHAR(50) NULL");
        ensureColumn("lis_interface_dept", "dept_type_code", "VARCHAR(20) NULL");
        ensureColumn("lis_interface_dept", "dept_type_name", "VARCHAR(50) NULL");
        ensureColumn("lis_interface_dept", "center_flag", "TINYINT DEFAULT 0");
        ensureColumn("lis_interface_dept", "enabled", "TINYINT DEFAULT 1");
        ensureColumn("lis_interface_order_combo", "charge_status", "VARCHAR(20) DEFAULT '0'");
        ensureColumn("lis_interface_task", "start_time", "DATETIME NULL");
        ensureColumn("lis_interface_task", "end_time", "DATETIME NULL");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_task_log (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "task_id BIGINT," +
                "task_name VARCHAR(120)," +
                "source_id BIGINT," +
                "sync_type VARCHAR(30)," +
                "trigger_type VARCHAR(20)," +
                "start_time DATETIME NOT NULL," +
                "end_time DATETIME," +
                "duration_ms BIGINT," +
                "status VARCHAR(20)," +
                "total_count INT DEFAULT 0," +
                "insert_count INT DEFAULT 0," +
                "update_count INT DEFAULT 0," +
                "skip_count INT DEFAULT 0," +
                "fail_count INT DEFAULT 0," +
                "message VARCHAR(1000)," +
                "INDEX idx_interface_task_log_time (start_time)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_sync_log (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "task_log_id BIGINT," +
                "task_id BIGINT," +
                "source_id BIGINT," +
                "sync_type VARCHAR(30)," +
                "data_key VARCHAR(150)," +
                "operation_type VARCHAR(20)," +
                "status VARCHAR(20)," +
                "message VARCHAR(1000)," +
                "data_json TEXT," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "INDEX idx_interface_sync_log_time (created_at)," +
                "INDEX idx_interface_sync_log_type (sync_type, status)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_sync_config (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "sync_type VARCHAR(30) NOT NULL," +
                "incremental_enabled TINYINT DEFAULT 1," +
                "order_batch_size INT DEFAULT 200," +
                "row_batch_size INT DEFAULT 2000," +
                "query_timeout_seconds INT DEFAULT 30," +
                "lock_timeout_seconds INT DEFAULT 300," +
                "overlap_seconds INT DEFAULT 60," +
                "catchup_hours INT DEFAULT 72," +
                "retry_enabled TINYINT DEFAULT 1," +
                "retry_intervals VARCHAR(255) DEFAULT '60,300,900,1800'," +
                "max_retry_count INT DEFAULT 10," +
                "stage_retention_hours INT DEFAULT 24," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_sync_config (source_id, sync_type)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        ensureColumn("lis_interface_sync_config", "catchup_hours", "INT DEFAULT 72");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_sync_cursor (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "sync_type VARCHAR(30) NOT NULL," +
                "last_update_time DATETIME(3)," +
                "last_order_no VARCHAR(100)," +
                "locked_by VARCHAR(100)," +
                "lock_until DATETIME," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_sync_cursor (source_id, sync_type)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_order_retry (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "sync_type VARCHAR(30) NOT NULL," +
                "his_order_no VARCHAR(100) NOT NULL," +
                "error_code VARCHAR(60)," +
                "error_message VARCHAR(1000)," +
                "missing_codes TEXT," +
                "retry_count INT DEFAULT 0," +
                "next_retry_time DATETIME," +
                "last_retry_time DATETIME," +
                "status VARCHAR(20) DEFAULT 'PENDING'," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_order_retry (source_id, sync_type, his_order_no)," +
                "INDEX idx_interface_order_retry_due (status, next_retry_time)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_order_status_retry (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "source_id BIGINT NOT NULL," +
                "brxx_id INT," +
                "his_order_no VARCHAR(100) NOT NULL," +
                "sqdzt INT NOT NULL," +
                "visit_type VARCHAR(20)," +
                "error_message VARCHAR(1000)," +
                "retry_count INT DEFAULT 0," +
                "next_retry_time DATETIME," +
                "status VARCHAR(20) DEFAULT 'PENDING'," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_order_status_retry (source_id, his_order_no, sqdzt)," +
                "INDEX idx_interface_order_status_retry_due (status, next_retry_time)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS lis_interface_order_combo_stage (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "batch_no VARCHAR(64) NOT NULL," +
                "source_id BIGINT NOT NULL," +
                "order_key VARCHAR(255) NOT NULL," +
                "his_order_no VARCHAR(100) NOT NULL," +
                "his_order_item_no VARCHAR(100)," +
                "his_combo_code VARCHAR(100)," +
                "his_combo_name VARCHAR(255)," +
                "source_update_time DATETIME," +
                "source_json LONGTEXT NOT NULL," +
                "validation_status VARCHAR(20) DEFAULT 'PENDING'," +
                "error_message VARCHAR(1000)," +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE KEY uk_interface_order_combo_stage (batch_no, order_key)," +
                "INDEX idx_interface_order_combo_stage_order (batch_no, his_order_no)," +
                "INDEX idx_interface_order_combo_stage_time (created_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        ensureIndex("lis_interface_order_combo", "idx_interface_order_combo_source_order",
                "(source_id, his_order_no)");
        ensureIndex("lis_interface_task_log", "idx_interface_task_log_source_time",
                "(source_id, start_time)");
        ensureIndex("lis_interface_sync_log", "idx_interface_sync_log_source_time",
                "(source_id, created_at)");
    }

    private void ensureColumn(String table, String column, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() " +
                        "AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                table,
                column
        );
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void ensureIndex(String table, String indexName, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() " +
                        "AND TABLE_NAME = ? AND INDEX_NAME = ?",
                Integer.class,
                table,
                indexName
        );
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD INDEX " + indexName + " " + definition);
        }
    }

    public Map<String, Object> listDataSources(String keyword, int page, int pageSize) {
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (StringUtils.hasText(keyword)) {
            String value = "%" + keyword.trim() + "%";
            where.append(" AND (source_name LIKE ? OR COALESCE(host, '') LIKE ? ")
                    .append("OR COALESCE(database_name, '') LIKE ? OR COALESCE(username, '') LIKE ? ")
                    .append("OR COALESCE(instance_name, '') LIKE ?)");
            for (int i = 0; i < 5; i++) args.add(value);
        }
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lis_interface_datasource" + where,
                Long.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT id, source_name AS sourceName, db_type AS dbType, host, port, " +
                        "instance_name AS instanceName, database_name AS databaseName, username, " +
                        "timeout_seconds AS timeoutSeconds, combo_view_name AS comboViewName, " +
                        "item_view_name AS itemViewName, user_view_name AS userViewName, " +
                        "dept_view_name AS deptViewName, patient_view_name AS patientViewName, " +
                        "order_combo_view_name AS orderComboViewName, organize_id AS organizeId, " +
                        "order_status_callback_enabled AS orderStatusCallbackEnabled, " +
                        "outpatient_status_procedure AS outpatientStatusProcedure, " +
                        "inpatient_status_procedure AS inpatientStatusProcedure, " +
                        "enabled, last_test_status AS lastTestStatus, last_test_message AS lastTestMessage, " +
                        "DATE_FORMAT(last_test_time, '%Y-%m-%d %H:%i:%s') AS lastTestTime, " +
                        "DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS createdAt, " +
                        "DATE_FORMAT(updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt " +
                        "FROM lis_interface_datasource" + where +
                        " ORDER BY enabled DESC, id DESC LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        return pageResult(list, total, safePage, safeSize);
    }

    public Map<String, Object> saveDataSource(Map<String, Object> data) {
        String sourceName = text(data.get("sourceName"));
        if (!StringUtils.hasText(sourceName)) {
            throw new IllegalArgumentException("数据源名称不能为空");
        }
        Long id = longValue(data.get("id"));
        String dbType = defaultText(data.get("dbType"), "SQLSERVER").toUpperCase(Locale.ROOT);
        String organizeId = text(data.get("organizeId"));
        int orderStatusCallbackEnabled = defaultInt(data.get("orderStatusCallbackEnabled"), 0);
        if (orderStatusCallbackEnabled == 1 && !StringUtils.hasText(organizeId)) {
            throw new IllegalArgumentException("启用申请单状态回写时，机构ID不能为空");
        }
        String password = text(data.get("password"));
        if (id != null && !StringUtils.hasText(password)) {
            List<String> passwords = jdbcTemplate.queryForList(
                    "SELECT password FROM lis_interface_datasource WHERE id = ? LIMIT 1",
                    String.class,
                    id
            );
            if (!passwords.isEmpty()) password = passwords.get(0);
        }
        List<Object> args = new ArrayList<>();
        args.add(sourceName);
        args.add(dbType);
        args.add(text(data.get("host")));
        args.add(intValue(data.get("port")));
        args.add(text(data.get("instanceName")));
        args.add(text(data.get("databaseName")));
        args.add(text(data.get("username")));
        args.add(password);
        args.add(defaultInt(data.get("timeoutSeconds"), 10));
        args.add(defaultText(data.get("comboViewName"), "V_HIS_COMBO_PROJECT"));
        args.add(defaultText(data.get("itemViewName"), "V_HIS_ITEM_PROJECT"));
        args.add(defaultText(data.get("userViewName"), "V_HIS_USER"));
        args.add(defaultText(data.get("deptViewName"), "V_HIS_DEPT"));
        args.add(defaultText(data.get("patientViewName"), "V_HIS_PATIENT"));
        args.add(defaultText(data.get("orderComboViewName"), "V_HIS_COMBO_ORDER"));
        args.add(organizeId);
        args.add(orderStatusCallbackEnabled);
        args.add(defaultText(data.get("outpatientStatusProcedure"), "listohis_Updatemzzt"));
        args.add(defaultText(data.get("inpatientStatusProcedure"), "listohis_Updatelsyzzt"));
        args.add(defaultInt(data.get("enabled"), 1));

        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_datasource (source_name, db_type, host, port, instance_name, database_name, " +
                            "username, password, timeout_seconds, combo_view_name, item_view_name, user_view_name, " +
                            "dept_view_name, patient_view_name, order_combo_view_name, organize_id, " +
                            "order_status_callback_enabled, outpatient_status_procedure, inpatient_status_procedure, enabled) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    args.toArray()
            );
            id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            args.add(id);
            jdbcTemplate.update(
                    "UPDATE lis_interface_datasource SET source_name = ?, db_type = ?, host = ?, port = ?, " +
                            "instance_name = ?, database_name = ?, username = ?, password = ?, timeout_seconds = ?, " +
                            "combo_view_name = ?, item_view_name = ?, user_view_name = ?, dept_view_name = ?, " +
                            "patient_view_name = ?, order_combo_view_name = ?, organize_id = ?, " +
                            "order_status_callback_enabled = ?, outpatient_status_procedure = ?, " +
                            "inpatient_status_procedure = ?, enabled = ? WHERE id = ?",
                    args.toArray()
            );
        }
        return result(true, "保存成功", "id", id);
    }

    public void deleteDataSource(Long id) {
        for (String table : Arrays.asList(
                "lis_interface_combo", "lis_interface_item", "lis_interface_user",
                "lis_interface_dept", "lis_interface_patient", "lis_interface_order_combo")) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE source_id = ?", id);
        }
        jdbcTemplate.update("DELETE FROM lis_interface_order_combo_stage WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_order_retry WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_order_status_retry WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_sync_cursor WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_sync_config WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_sync_log WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_task_log WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_task WHERE source_id = ?", id);
        jdbcTemplate.update("DELETE FROM lis_interface_datasource WHERE id = ?", id);
    }

    public Map<String, Object> listSyncConfigs(Long sourceId, String syncType, int page, int pageSize) {
        ensureDefaultSyncConfigs();
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        StringBuilder where = new StringBuilder(
                " FROM lis_interface_sync_config c " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = c.source_id WHERE 1 = 1"
        );
        List<Object> args = new ArrayList<>();
        if (sourceId != null) {
            where.append(" AND c.source_id = ?");
            args.add(sourceId);
        }
        if (StringUtils.hasText(syncType)) {
            where.append(" AND c.sync_type = ?");
            args.add(normalizeSyncType(syncType));
        }
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + where,
                Long.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT c.id, c.source_id AS sourceId, d.source_name AS sourceName, c.sync_type AS syncType, " +
                        "c.incremental_enabled AS incrementalEnabled, c.order_batch_size AS orderBatchSize, " +
                        "c.row_batch_size AS rowBatchSize, c.query_timeout_seconds AS queryTimeoutSeconds, " +
                        "c.lock_timeout_seconds AS lockTimeoutSeconds, c.overlap_seconds AS overlapSeconds, " +
                        "c.catchup_hours AS catchupHours, " +
                        "c.retry_enabled AS retryEnabled, c.retry_intervals AS retryIntervals, " +
                        "c.max_retry_count AS maxRetryCount, c.stage_retention_hours AS stageRetentionHours, " +
                        "DATE_FORMAT(c.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt" + where +
                        " ORDER BY d.source_name, c.sync_type LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        return pageResult(list, total, safePage, safeSize);
    }

    public Map<String, Object> saveSyncConfig(Map<String, Object> data) {
        Long sourceId = longValue(data.get("sourceId"));
        if (sourceId == null) throw new IllegalArgumentException("请选择数据源");
        String syncType = normalizeSyncType(text(data.get("syncType")));
        requireDataSource(sourceId);
        int orderBatchSize = boundedInt(data.get("orderBatchSize"), 200, 1, 1000);
        int rowBatchSize = boundedInt(data.get("rowBatchSize"), 2000, 100, 20000);
        int queryTimeoutSeconds = boundedInt(data.get("queryTimeoutSeconds"), 30, 1, 600);
        int lockTimeoutSeconds = boundedInt(data.get("lockTimeoutSeconds"), 300, 30, 7200);
        int overlapSeconds = boundedInt(data.get("overlapSeconds"), 60, 0, 3600);
        int catchupHours = boundedInt(data.get("catchupHours"), 72, 1, 720);
        int maxRetryCount = boundedInt(data.get("maxRetryCount"), 10, 0, 100);
        int stageRetentionHours = boundedInt(data.get("stageRetentionHours"), 24, 1, 720);
        String retryIntervals = normalizeRetryIntervals(data.get("retryIntervals"));
        int incrementalEnabled = boolValue(data.containsKey("incrementalEnabled") ? data.get("incrementalEnabled") : 1);
        int retryEnabled = boolValue(data.containsKey("retryEnabled") ? data.get("retryEnabled") : 1);
        jdbcTemplate.update(
                "INSERT INTO lis_interface_sync_config (source_id, sync_type, incremental_enabled, order_batch_size, " +
                        "row_batch_size, query_timeout_seconds, lock_timeout_seconds, overlap_seconds, catchup_hours, retry_enabled, " +
                        "retry_intervals, max_retry_count, stage_retention_hours) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE incremental_enabled = VALUES(incremental_enabled), " +
                        "order_batch_size = VALUES(order_batch_size), row_batch_size = VALUES(row_batch_size), " +
                        "query_timeout_seconds = VALUES(query_timeout_seconds), lock_timeout_seconds = VALUES(lock_timeout_seconds), " +
                        "overlap_seconds = VALUES(overlap_seconds), catchup_hours = VALUES(catchup_hours), retry_enabled = VALUES(retry_enabled), " +
                        "retry_intervals = VALUES(retry_intervals), max_retry_count = VALUES(max_retry_count), " +
                        "stage_retention_hours = VALUES(stage_retention_hours)",
                sourceId, syncType, incrementalEnabled, orderBatchSize, rowBatchSize, queryTimeoutSeconds,
                lockTimeoutSeconds, overlapSeconds, catchupHours, retryEnabled, retryIntervals, maxRetryCount,
                stageRetentionHours
        );
        return result(true, "配置保存成功");
    }

    public Map<String, Object> listOrderRetries(Long sourceId, String syncType, String status,
                                                boolean excludeChargeErrors, String startTime,
                                                String endTime, int page, int pageSize) {
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        StringBuilder where = new StringBuilder(
                " FROM lis_interface_order_retry r " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = r.source_id WHERE 1 = 1"
        );
        List<Object> args = new ArrayList<>();
        if (sourceId != null) {
            where.append(" AND r.source_id = ?");
            args.add(sourceId);
        }
        if (StringUtils.hasText(syncType)) {
            where.append(" AND r.sync_type = ?");
            args.add(normalizeSyncType(syncType));
        }
        if (StringUtils.hasText(status)) {
            where.append(" AND r.status = ?");
            args.add(status.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(startTime)) {
            where.append(" AND r.created_at >= ?");
            args.add(startTime.trim());
        }
        if (StringUtils.hasText(endTime)) {
            where.append(" AND r.created_at <= ?");
            args.add(endTime.trim());
        }
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + where,
                Long.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT r.id, r.source_id AS sourceId, d.source_name AS sourceName, r.sync_type AS syncType, " +
                        "r.his_order_no AS hisOrderNo, r.error_code AS errorCode, r.error_message AS errorMessage, " +
                        "r.missing_codes AS missingCodes, r.retry_count AS retryCount, " +
                        "DATE_FORMAT(r.next_retry_time, '%Y-%m-%d %H:%i:%s') AS nextRetryTime, " +
                        "DATE_FORMAT(r.last_retry_time, '%Y-%m-%d %H:%i:%s') AS lastRetryTime, r.status, " +
                        "DATE_FORMAT(r.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt, " +
                        "DATE_FORMAT(r.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt" + where +
                        " ORDER BY CASE WHEN r.status = 'PENDING' THEN 0 ELSE 1 END, " +
                        "r.next_retry_time, r.id DESC LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        return pageResult(list, total, safePage, safeSize);
    }

    public Map<String, Object> retryOrderNow(Long id) {
        Map<String, Object> retry = requireOrderRetry(id);
        Long sourceId = longValue(retry.get("sourceId"));
        String orderNo = text(retry.get("hisOrderNo"));
        jdbcTemplate.update(
                "UPDATE lis_interface_order_retry SET last_retry_time = NOW(), updated_at = NOW() WHERE id = ?",
                id
        );
        Map<String, Object> syncResult = syncOrderComboOrderNumbers(sourceId, Collections.singletonList(orderNo), null, null,
                "RETRY", false);
        if (Boolean.TRUE.equals(syncResult.get("success"))) {
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_retry SET status = 'RESOLVED', last_retry_time = NOW(), " +
                            "next_retry_time = NULL, updated_at = NOW() WHERE id = ?",
                    id
            );
        }
        return syncResult;
    }

    public Map<String, Object> ignoreOrderRetry(Long id) {
        requireOrderRetry(id);
        jdbcTemplate.update(
                "UPDATE lis_interface_order_retry SET status = 'IGNORED', next_retry_time = NULL, updated_at = NOW() WHERE id = ?",
                id
        );
        return result(true, "已忽略该失败申请单");
    }

    public Map<String, Object> testDataSource(Long id) {
        Map<String, Object> source = requireDataSource(id);
        return testDataSource(source);
    }

    public Map<String, Object> testDataSource(Map<String, Object> data) {
        Long id = longValue(data.get("id"));
        Map<String, Object> source = data;
        if (id != null && !StringUtils.hasText(text(data.get("password")))) {
            source = requireDataSource(id);
        }
        long start = System.currentTimeMillis();
        try (Connection ignored = openConnection(source)) {
            long duration = System.currentTimeMillis() - start;
            if (id != null) {
                jdbcTemplate.update(
                        "UPDATE lis_interface_datasource SET last_test_status = 'SUCCESS', last_test_message = ?, last_test_time = NOW() WHERE id = ?",
                        "连接成功，耗时 " + duration + " ms",
                        id
                );
            }
            return result(true, "连接成功，耗时 " + duration + " ms");
        } catch (Exception e) {
            if (id != null) {
                jdbcTemplate.update(
                        "UPDATE lis_interface_datasource SET last_test_status = 'FAILED', last_test_message = ?, last_test_time = NOW() WHERE id = ?",
                        abbreviate(e.getMessage(), 500),
                        id
                );
            }
            return result(false, "连接失败：" + e.getMessage());
        }
    }

    public List<Map<String, Object>> searchHisCombos(Long sourceId, String keyword) {
        String value = text(keyword);
        StringBuilder sql = new StringBuilder(
                "SELECT c.id, c.source_id AS sourceId, d.source_name AS sourceName, " +
                        "c.his_combo_code AS hisComboCode, c.his_combo_name AS hisComboName, c.amount, " +
                        "DATE_FORMAT(c.source_update_time, '%Y-%m-%d %H:%i:%s') AS updateTime, " +
                        "DATE_FORMAT(c.sync_time, '%Y-%m-%d %H:%i:%s') AS syncTime " +
                        "FROM lis_interface_combo c " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = c.source_id WHERE 1 = 1"
        );
        List<Object> args = new ArrayList<>();
        if (sourceId != null) {
            sql.append(" AND c.source_id = ?");
            args.add(sourceId);
        }
        if (StringUtils.hasText(value)) {
            sql.append(" AND (c.his_combo_code LIKE ? OR COALESCE(c.his_combo_name, '') LIKE ?)");
            args.add("%" + value + "%");
            args.add("%" + value + "%");
            sql.append(" ORDER BY CASE WHEN c.his_combo_code = ? THEN 0 ELSE 1 END, c.id DESC LIMIT 100");
            args.add(value);
        } else {
            sql.append(" ORDER BY d.source_name, c.id DESC");
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> response = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("id"));
            item.put("sourceId", row.get("sourceId"));
            item.put("sourceName", row.get("sourceName"));
            item.put("hisComboCode", pick(row, "hisComboCode", "his_combo_code"));
            item.put("hisComboName", pick(row, "hisComboName", "his_combo_name"));
            item.put("amount", row.get("amount"));
            item.put("updateTime", pick(row, "updateTime", "update_time"));
            item.put("syncTime", pick(row, "syncTime", "sync_time"));
            response.add(item);
        }
        return response;
    }

    public Map<String, Object> listMirrorData(String syncType, Long sourceId, String keyword,
                                              String startTime, String endTime, int page, int pageSize) {
        String type = normalizeSyncType(syncType);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(500, Math.max(1, pageSize));
        int offset = (safePage - 1) * safeSize;
        String table;
        String codeColumn;
        String nameColumn;
        switch (type) {
            case "COMBO" -> { table = "lis_interface_combo"; codeColumn = "his_combo_code"; nameColumn = "his_combo_name"; }
            case "ITEM" -> { table = "lis_interface_item"; codeColumn = "his_item_code"; nameColumn = "his_item_name"; }
            case "USER" -> { table = "lis_interface_user"; codeColumn = "his_user_code"; nameColumn = "his_user_name"; }
            case "DEPT" -> { table = "lis_interface_dept"; codeColumn = "his_dept_code"; nameColumn = "his_dept_name"; }
            case "PATIENT" -> { table = "lis_interface_patient"; codeColumn = "his_patient_id"; nameColumn = "patient_name"; }
            case "ORDER_COMBO" -> { table = "lis_interface_order_combo"; codeColumn = "his_order_no"; nameColumn = "patient_name"; }
            default -> throw new IllegalArgumentException("不支持的同步类型");
        }
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (sourceId != null) {
            where.append(" AND m.source_id = ?");
            args.add(sourceId);
        }
        if (StringUtils.hasText(keyword)) {
            if ("ORDER_COMBO".equals(type)) {
                where.append(" AND (m.his_order_no LIKE ? OR COALESCE(m.patient_name, '') LIKE ? ")
                        .append("OR m.his_combo_code LIKE ? OR COALESCE(m.his_combo_name, '') LIKE ?)");
                for (int i = 0; i < 4; i++) args.add("%" + keyword.trim() + "%");
            } else if ("USER".equals(type)) {
                where.append(" AND (m.his_user_code LIKE ? OR COALESCE(m.user_account, '') LIKE ? ")
                        .append("OR COALESCE(m.his_user_name, '') LIKE ?)");
                for (int i = 0; i < 3; i++) args.add("%" + keyword.trim() + "%");
            } else {
                where.append(" AND (m.").append(codeColumn).append(" LIKE ? OR COALESCE(m.")
                        .append(nameColumn).append(", '') LIKE ?)");
                args.add("%" + keyword.trim() + "%");
                args.add("%" + keyword.trim() + "%");
            }
        }
        if (StringUtils.hasText(startTime)) {
            where.append(" AND m.sync_time >= ?");
            args.add(startTime.trim());
        }
        if (StringUtils.hasText(endTime)) {
            where.append(" AND m.sync_time <= ?");
            args.add(endTime.trim());
        }
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " m " + where,
                Integer.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add(offset);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT m.*, d.source_name AS source_name FROM " + table + " m " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = m.source_id" +
                        where + " ORDER BY m.sync_time DESC, m.id DESC LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("list", normalizeRows(list));
        response.put("total", total == null ? 0 : total);
        return response;
    }

    public Map<String, Object> listHisCandidates(String syncType, Long sourceId, String keyword,
                                                  String startTime, String endTime, int page, int pageSize) {
        String type = normalizeSyncType(syncType);
        Map<String, Object> source = sourceId == null ? firstEnabledDataSource() : requireDataSource(sourceId);
        if (source == null) {
            throw new IllegalArgumentException("请先配置并启用 HIS 接口数据源");
        }
        Long resolvedSourceId = ((Number) source.get("id")).longValue();
        String viewName = safeIdentifier(resolveViewName(source, type));
        String dbType = defaultText(source.get("dbType"), "SQLSERVER");
        String codeColumn = candidateCodeColumn(type);
        String nameColumn = candidateNameColumn(type);
        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(viewName).append(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (StringUtils.hasText(keyword)) {
            if ("ORDER_COMBO".equals(type)) {
                sql.append(" AND (his_order_no LIKE ? OR COALESCE(patient_name, '') LIKE ? ")
                        .append("OR his_combo_code LIKE ? OR COALESCE(his_combo_name, '') LIKE ?)");
                for (int i = 0; i < 4; i++) args.add("%" + keyword.trim() + "%");
            } else if ("USER".equals(type)) {
                sql.append(" AND (his_user_code LIKE ? OR COALESCE(user_account, '') LIKE ? ")
                        .append("OR COALESCE(his_user_name, '') LIKE ?)");
                for (int i = 0; i < 3; i++) args.add("%" + keyword.trim() + "%");
            } else {
                sql.append(" AND (").append(castString(codeColumn, dbType)).append(" LIKE ? OR COALESCE(")
                        .append(nameColumn).append(", '') LIKE ?)");
                args.add("%" + keyword.trim() + "%");
                args.add("%" + keyword.trim() + "%");
            }
        }
        if (StringUtils.hasText(startTime)) {
            sql.append(" AND update_time >= ?");
            args.add(startTime.trim());
        }
        if (StringUtils.hasText(endTime)) {
            sql.append(" AND update_time <= ?");
            args.add(endTime.trim());
        }
        sql.append(" ORDER BY update_time DESC");
        List<Map<String, Object>> sourceRows = queryExternal(source, sql.toString(), args);

        Map<String, Boolean> orderChargePaid = new LinkedHashMap<>();
        if ("ORDER_COMBO".equals(type)) {
            for (Map<String, Object> row : sourceRows) {
                String orderNo = pick(row, "his_order_no", "order_no", "application_no", "sqdh");
                if (!StringUtils.hasText(orderNo)) continue;
                boolean paid = isChargePaid(pickObject(row, "charge_status", "chargeStatus", "sfzt", "charge_flag"));
                orderChargePaid.merge(orderNo, paid, (left, right) -> left && right);
            }
        }

        int safePage = Math.max(1, page);
        int safeSize = Math.min(500, Math.max(1, pageSize));
        int fromIndex = Math.min(sourceRows.size(), (safePage - 1) * safeSize);
        int toIndex = Math.min(sourceRows.size(), fromIndex + safeSize);
        List<Map<String, Object>> pageRows = fromIndex >= sourceRows.size()
                ? Collections.emptyList()
                : sourceRows.subList(fromIndex, toIndex);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> row : pageRows) {
            String key = dataKey(type, row);
            Map<String, Object> mirrorRow = findMirrorRecord(type, resolvedSourceId, key);
            Map<String, Object> item = toCandidateRow(type, row, mirrorRow);
            item.put("sourceId", resolvedSourceId);
            item.put("sourceName", source.get("sourceName"));
            if ("ORDER_COMBO".equals(type)) {
                String orderNo = pick(row, "his_order_no", "order_no", "application_no", "sqdh");
                item.put("orderChargePaid", orderChargePaid.getOrDefault(orderNo, false));
            }
            list.add(item);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("list", list);
        response.put("total", sourceRows.size());
        response.put("sourceId", resolvedSourceId);
        return response;
    }

    private OrderComboSyncOutcome syncOrderComboScheduled(Map<String, Object> source, Long taskLogId, Long taskId) {
        Long sourceId = ((Number) source.get("id")).longValue();
        OrderComboSyncConfig config = getSyncConfig(sourceId, "ORDER_COMBO");
        OrderComboSyncOutcome outcome = new OrderComboSyncOutcome();
        String lockOwner = taskLockOwner(taskId);
        if (!tryAcquireSyncLock(sourceId, "ORDER_COMBO", lockOwner, config.lockTimeoutSeconds)) {
            outcome.message = "上一轮组合项目单同步仍在执行，本轮已跳过";
            return outcome;
        }
        try {
            Map<String, Object> cursor = getSyncCursor(sourceId, "ORDER_COMBO");
            List<Map<String, Object>> changedRows = queryChangedOrderCombos(source, cursor, config);
            List<String> orderNos = changedRows.stream()
                    .map(row -> pick(row, "his_order_no", "order_no", "application_no", "sqdh"))
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());
            if (!orderNos.isEmpty()) {
                OrderComboSyncOutcome changedOutcome = runOrderComboOrderNumbers(source, orderNos, taskLogId, taskId,
                        "SCHEDULED", true, config);
                mergeOutcome(outcome, changedOutcome);
            }
            if (config.retryEnabled == 1) {
                OrderComboSyncOutcome retryOutcome = processDueOrderRetries(source, taskLogId, taskId, config);
                mergeOutcome(outcome, retryOutcome);
            }
            cleanupOrderComboStages(config.stageRetentionHours);
            outcome.message = outcome.stats.failed > 0
                    ? "同步完成，失败 " + outcome.stats.failed + " 个申请单，已进入重试队列"
                    : "同步完成";
            return outcome;
        } finally {
            releaseSyncLock(sourceId, "ORDER_COMBO", lockOwner);
        }
    }

    private List<Map<String, Object>> queryChangedOrderCombos(Map<String, Object> source,
                                                               Map<String, Object> cursor,
                                                               OrderComboSyncConfig config) {
        Long sourceId = ((Number) source.get("id")).longValue();
        String viewName = safeIdentifier(resolveViewName(source, "ORDER_COMBO"));
        String dbType = defaultText(source.get("dbType"), "SQLSERVER").toUpperCase(Locale.ROOT);
        boolean useIncremental = config.incrementalEnabled == 1;
        LocalDateTime cursorTime = useIncremental && cursor != null
                ? dateTimeValue(cursor.get("lastUpdateTime"))
                : null;
        LocalDateTime queryFrom = null;
        if (useIncremental) {
            LocalDateTime catchupStart = LocalDateTime.now().minusHours(config.catchupHours);
            if (cursorTime != null) {
                queryFrom = cursorTime.minusSeconds(config.overlapSeconds);
            }
            if (queryFrom == null || catchupStart.isBefore(queryFrom)) {
                queryFrom = catchupStart;
            }
        }

        int pageSize = Math.max(1, config.orderBatchSize);
        int maxScanRows = Math.min(20000, pageSize * 20);
        int offset = 0;
        List<Map<String, Object>> result = new ArrayList<>();
        while (result.size() < pageSize && offset < maxScanRows) {
            int fetchSize = Math.min(pageSize, maxScanRows - offset);
            StringBuilder sql = new StringBuilder()
                    .append("SELECT his_order_no, MAX(update_time) AS max_update_time, ")
                    .append("MAX(CASE WHEN COALESCE(charge_status, '0') = '2' THEN 1 ELSE 0 END) AS refund_flag ")
                    .append("FROM ").append(viewName);
            List<Object> args = new ArrayList<>();
            if (queryFrom != null) {
                sql.append(" WHERE update_time >= ?");
                args.add(Timestamp.valueOf(queryFrom));
            }
            sql.append(" GROUP BY his_order_no")
                    .append(" HAVING MIN(CASE WHEN COALESCE(charge_status, '0') = '1' THEN 1 ELSE 0 END) = 1")
                    .append(" OR MAX(CASE WHEN COALESCE(charge_status, '0') = '2' THEN 1 ELSE 0 END) = 1")
                    .append(" ORDER BY MAX(update_time), his_order_no");
            if ("MYSQL".equals(dbType)) {
                sql.append(" LIMIT ? OFFSET ?");
                args.add(fetchSize);
                args.add(offset);
            } else {
                sql.append(" OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
                args.add(offset);
                args.add(fetchSize);
            }

            List<Map<String, Object>> rows = queryExternal(source, sql.toString(), args, config.queryTimeoutSeconds);
            if (rows.isEmpty()) break;

            List<String> pageOrderNos = rows.stream()
                    .map(row -> pick(row, "his_order_no", "order_no", "application_no", "sqdh"))
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());
            Map<String, Map<String, Object>> mirrorStates = loadOrderComboMirrorStates(sourceId, pageOrderNos);
            for (Map<String, Object> row : rows) {
                String orderNo = pick(row, "his_order_no", "order_no", "application_no", "sqdh");
                if (!StringUtils.hasText(orderNo)) continue;
                if (!useIncremental || shouldSyncOrderCombo(row, mirrorStates.get(orderNo))) {
                    result.add(row);
                    if (result.size() >= pageSize) break;
                }
            }
            offset += rows.size();
            if (rows.size() < fetchSize) break;
        }
        return result;
    }

    private Map<String, Map<String, Object>> loadOrderComboMirrorStates(Long sourceId, List<String> orderNos) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        if (orderNos == null || orderNos.isEmpty()) return result;
        String placeholders = orderNos.stream().map(ignored -> "?").collect(java.util.stream.Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(sourceId);
        args.addAll(orderNos);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT his_order_no AS hisOrderNo, MAX(source_update_time) AS sourceUpdateTime, " +
                        "MAX(CASE WHEN source_status = '2' OR charge_status = '2' THEN 1 ELSE 0 END) AS refunded " +
                        "FROM lis_interface_order_combo WHERE source_id = ? " +
                        "AND his_order_no IN (" + placeholders + ") GROUP BY his_order_no",
                args.toArray()
        );
        for (Map<String, Object> row : rows) {
            String orderNo = pick(row, "hisOrderNo", "his_order_no");
            if (StringUtils.hasText(orderNo)) result.put(orderNo, row);
        }
        return result;
    }

    private boolean shouldSyncOrderCombo(Map<String, Object> sourceRow, Map<String, Object> mirrorRow) {
        if (mirrorRow == null) return true;
        boolean sourceRefunded = defaultInt(sourceRow.get("refund_flag"), 0) == 1;
        boolean mirrorRefunded = defaultInt(mirrorRow.get("refunded"), 0) == 1;
        if (sourceRefunded && mirrorRefunded) return false;
        if (sourceRefunded) return true;
        LocalDateTime sourceUpdateTime = pickDateTime(sourceRow,
                "max_update_time", "maxUpdateTime", "update_time", "updateTime");
        LocalDateTime mirrorUpdateTime = pickDateTime(mirrorRow,
                "sourceUpdateTime", "source_update_time");
        if (sourceUpdateTime != null && (mirrorUpdateTime == null || sourceUpdateTime.isAfter(mirrorUpdateTime))) {
            return true;
        }
        return false;
    }

    private OrderComboSyncOutcome runOrderComboOrderNumbers(Map<String, Object> source,
                                                            List<String> orderNos,
                                                            Long taskLogId,
                                                            Long taskId,
                                                            String triggerType,
                                                            boolean advanceCursor,
                                                            OrderComboSyncConfig config) {
        Long sourceId = ((Number) source.get("id")).longValue();
        String lockOwner = taskLockOwner(taskId);
        if (!tryAcquireSyncLock(sourceId, "ORDER_COMBO", lockOwner, config.lockTimeoutSeconds)) {
            OrderComboSyncOutcome outcome = new OrderComboSyncOutcome();
            outcome.message = "组合项目单同步正在执行，请稍后重试";
            return outcome;
        }
        try {
            return runOrderComboOrderNumbersInternal(source, orderNos, taskLogId, taskId, triggerType,
                    advanceCursor, config);
        } finally {
            releaseSyncLock(sourceId, "ORDER_COMBO", lockOwner);
        }
    }

    private Map<String, Object> syncOrderComboOrderNumbers(Long sourceId,
                                                           List<String> orderNos,
                                                           Long taskLogId,
                                                           Long taskId,
                                                           String triggerType,
                                                           boolean advanceCursor) {
        Map<String, Object> source = requireDataSource(sourceId);
        OrderComboSyncConfig config = getSyncConfig(sourceId, "ORDER_COMBO");
        OrderComboSyncOutcome outcome = runOrderComboOrderNumbers(source, orderNos, taskLogId, taskId,
                triggerType, advanceCursor, config);
        Map<String, Object> response = result(outcome.stats.failed == 0, outcome.message);
        response.put("totalCount", outcome.stats.total);
        response.put("insertCount", outcome.stats.inserted);
        response.put("updateCount", outcome.stats.updated);
        response.put("skipCount", outcome.stats.skipped);
        response.put("failCount", outcome.stats.failed);
        return response;
    }

    private OrderComboSyncOutcome runOrderComboOrderNumbersInternal(Map<String, Object> source,
                                                                     List<String> orderNos,
                                                                     Long taskLogId,
                                                                     Long taskId,
                                                                     String triggerType,
                                                                     boolean advanceCursor,
                                                                     OrderComboSyncConfig config) {
        Long sourceId = ((Number) source.get("id")).longValue();
        OrderComboSyncOutcome outcome = new OrderComboSyncOutcome();
        List<String> cleanOrderNos = orderNos.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        if (cleanOrderNos.isEmpty()) {
            outcome.message = "没有需要同步的组合项目单";
            return outcome;
        }
        String batchNo = "OC" + UUID.randomUUID().toString().replace("-", "");
        int stagedRows = stageOrderComboRows(source, cleanOrderNos, batchNo, config);
        outcome.stats.total = stagedRows;
        if (stagedRows == 0) {
            for (String orderNo : cleanOrderNos) {
                outcome.stats.skipped++;
                insertSyncLog(taskLogId, taskId, sourceId, "ORDER_COMBO", orderNo, "SKIP", "SUCCESS",
                        "HIS 中未找到该申请单的完整组合信息", Collections.emptyMap());
            }
            return outcome;
        }

        Map<String, OrderComboValidationIssue> invalidOrders = validateStagedOrderChargeStatus(batchNo);
        Map<String, OrderComboValidationIssue> mappingIssues = validateStagedOrderCombos(batchNo);
        mappingIssues.forEach(invalidOrders::putIfAbsent);
        List<String> allOrders = listStagedOrderNos(batchNo);
        for (String orderNo : allOrders) {
            try {
                List<Map<String, Object>> orderRows = loadStagedOrderRows(batchNo, orderNo);
                if (isRefundedOrderRows(orderRows)) {
                    int refundedRows = refundOrder(sourceId, orderNo, orderRows);
                    if (refundedRows > 0) {
                        outcome.stats.updated += refundedRows;
                    } else {
                        outcome.stats.skipped++;
                    }
                    resolveOrderRetry(sourceId, orderNo);
                    insertSyncLog(taskLogId, taskId, sourceId, "ORDER_COMBO", orderNo, "REFUND", "SUCCESS",
                            "HIS 组合项目申请单已退费作废，LIS 已取消采样并隐藏", orderRows.isEmpty() ? Collections.emptyMap() : orderRows.get(0));
                    continue;
                }
                if (invalidOrders.containsKey(orderNo)) {
                    OrderComboValidationIssue issue = invalidOrders.get(orderNo);
                    String message = issue.message;
                    outcome.stats.failed++;
                    queueOrderRetry(sourceId, orderNo, issue.errorCode, message,
                            issue.missingCodes, config);
                    insertSyncLog(taskLogId, taskId, sourceId, "ORDER_COMBO", orderNo, "FAIL", "FAILED", message,
                            Collections.emptyMap());
                    continue;
                }
                OrderCounts counts = writeOrderComboTransaction(sourceId, orderNo, orderRows);
                outcome.stats.inserted += counts.inserted;
                outcome.stats.updated += counts.updated;
                outcome.stats.skipped += counts.skipped;
                for (Map<String, Object> row : orderRows) {
                    insertSyncLog(taskLogId, taskId, sourceId, "ORDER_COMBO", dataKey("ORDER_COMBO", row),
                            counts.lastOperation, "SUCCESS", "同步组合项目单 " + orderNo, row);
                }
                // HIS 申请单状态改为样本核收成功后回写，同步阶段只完成数据落库。
                resolveOrderRetry(sourceId, orderNo);
            } catch (Exception orderError) {
                outcome.stats.failed++;
                String message = buildOrderComboErrorContext(batchNo, orderNo) + "同步失败：" + orderError.getMessage();
                queueOrderRetry(sourceId, orderNo, "SYNC_FAILED", message, "", config);
                insertSyncLog(taskLogId, taskId, sourceId, "ORDER_COMBO", orderNo, "FAIL", "FAILED", message,
                        Collections.emptyMap());
            }
        }
        if (advanceCursor) {
            updateCursorFromStage(sourceId, batchNo);
        }
        outcome.message = outcome.stats.failed > 0 ? "同步完成，失败 " + outcome.stats.failed + " 个申请单" : "同步完成";
        return outcome;
    }

    private boolean isOrderStatusCallbackEnabled(Map<String, Object> source) {
        return defaultInt(source.get("orderStatusCallbackEnabled"), 0) == 1;
    }

    @Transactional
    public Map<String, Object> notifySampleOrderStatus(Integer brxxId, int sqdzt) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (brxxId == null || (sqdzt != 1 && sqdzt != 2 && sqdzt != 3)) {
            response.put("success", false);
            response.put("message", "样本或状态编号无效");
            return response;
        }
        List<Map<String, Object>> samples = jdbcTemplate.queryForList(
                "SELECT bgbh, brlb FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                brxxId
        );
        if (samples.isEmpty()) {
            response.put("success", false);
            response.put("message", "样本不存在");
            return response;
        }
        String orderNo = text(samples.get(0).get("bgbh"));
        if (!StringUtils.hasText(orderNo)) {
            response.put("success", false);
            response.put("message", "样本未关联 HIS 申请单，跳过状态回写");
            return response;
        }

        List<Long> sourceIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT source_id FROM lis_interface_order_combo WHERE his_order_no = ?",
                Long.class,
                orderNo
        );
        if (sourceIds.isEmpty()) {
            Map<String, Object> source = firstEnabledDataSource();
            if (source != null && source.get("id") instanceof Number) {
                sourceIds = Collections.singletonList(((Number) source.get("id")).longValue());
            }
        }
        if (sourceIds.isEmpty()) {
            response.put("success", false);
            response.put("message", "没有可用的 HIS 数据源");
            return response;
        }

        int success = 0;
        int failed = 0;
        String visitType = resolveSampleVisitType(brxxId, orderNo);
        for (Long sourceId : sourceIds) {
            try {
                notifyOrderStatusForSource(sourceId, brxxId, orderNo, visitType, sqdzt);
                success++;
            } catch (Exception e) {
                failed++;
                String message = "申请单[" + orderNo + "] HIS 状态回写为"
                        + orderStatusText(sqdzt) + "失败：" + e.getMessage();
                queueOrderStatusRetry(sourceId, brxxId, orderNo, visitType, sqdzt, message);
                insertSyncLog(null, null, sourceId, "ORDER_STATUS", orderNo, "UPDATE", "FAILED",
                        message, Collections.emptyMap());
            }
        }
        response.put("success", failed == 0);
        response.put("message", failed == 0
                ? "HIS 申请单状态已回写为" + orderStatusText(sqdzt)
                : "状态回写失败，已进入重试队列");
        response.put("orderNo", orderNo);
        response.put("sqdzt", sqdzt);
        response.put("successCount", success);
        response.put("failCount", failed);
        return response;
    }

    private void notifyOrderStatusForSource(Long sourceId, Integer brxxId, String orderNo,
                                            String visitType, int sqdzt) throws Exception {
        Map<String, Object> source = requireDataSource(sourceId);
        if (defaultInt(source.get("enabled"), 0) != 1 || !isOrderStatusCallbackEnabled(source)) {
            return;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM lis_interface_order_combo WHERE source_id = ? AND his_order_no = ? " +
                        "ORDER BY his_order_item_no",
                sourceId,
                orderNo
        );
        if (rows.isEmpty()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("visit_type", visitType);
            rows = Collections.singletonList(row);
        }
        Map<String, Object> callbackData = updateHisOrderStatus(source, orderNo, rows, sqdzt);
        resolveOrderStatusRetry(sourceId, orderNo, sqdzt);
        insertSyncLog(null, null, sourceId, "ORDER_STATUS", orderNo, "UPDATE", "SUCCESS",
                "HIS 申请单状态已回写为" + orderStatusText(sqdzt), callbackData);
    }

    private String resolveSampleVisitType(Integer brxxId, String orderNo) {
        try {
            List<String> visitTypes = jdbcTemplate.queryForList(
                    "SELECT visit_type FROM bgxt_patient_application WHERE application_no = ? LIMIT 1",
                    String.class,
                    orderNo
            );
            if (!visitTypes.isEmpty() && StringUtils.hasText(visitTypes.get(0))) {
                return normalizeVisitType(visitTypes.get(0));
            }
        } catch (Exception ignored) {
        }
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM bgxt_inpatient_application WHERE application_no = ?",
                    Integer.class,
                    orderNo
            );
            if (count != null && count > 0) {
                return "住院";
            }
        } catch (Exception ignored) {
        }
        try {
            Integer brlb = jdbcTemplate.queryForObject(
                    "SELECT brlb FROM bgxt_brxx WHERE brxx_id = ?",
                    Integer.class,
                    brxxId
            );
            return brlb != null && brlb == 2 ? "住院" : "门诊";
        } catch (Exception ignored) {
            return "门诊";
        }
    }

    private void queueOrderStatusRetry(Long sourceId, Integer brxxId, String orderNo,
                                       String visitType, int sqdzt, String errorMessage) {
        if (sqdzt == 3) {
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_status_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                            "updated_at = NOW() WHERE source_id = ? AND his_order_no = ? AND sqdzt = 2",
                    sourceId,
                    orderNo
            );
        }
        List<Integer> counts = jdbcTemplate.queryForList(
                "SELECT COALESCE(retry_count, 0) FROM lis_interface_order_status_retry " +
                        "WHERE source_id = ? AND his_order_no = ? AND sqdzt = ? LIMIT 1",
                Integer.class,
                sourceId,
                orderNo,
                sqdzt
        );
        int retryCount = (counts.isEmpty() ? 0 : counts.get(0)) + 1;
        boolean exhausted = retryCount >= 10;
        LocalDateTime nextRetry = exhausted ? null
                : LocalDateTime.now().plusSeconds(Math.min(1800, retryCount * 60L));
        jdbcTemplate.update(
                "INSERT INTO lis_interface_order_status_retry (source_id, brxx_id, his_order_no, sqdzt, visit_type, " +
                        "error_message, retry_count, next_retry_time, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE brxx_id = VALUES(brxx_id), visit_type = VALUES(visit_type), " +
                        "error_message = VALUES(error_message), retry_count = VALUES(retry_count), " +
                        "next_retry_time = VALUES(next_retry_time), status = VALUES(status), updated_at = NOW()",
                sourceId,
                brxxId,
                orderNo,
                sqdzt,
                visitType,
                abbreviate(errorMessage, 1000),
                retryCount,
                nextRetry == null ? null : Timestamp.valueOf(nextRetry),
                exhausted ? "EXHAUSTED" : "PENDING"
        );
    }

    private void resolveOrderStatusRetry(Long sourceId, String orderNo, int sqdzt) {
        if (sqdzt == 3) {
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_status_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                            "updated_at = NOW() WHERE source_id = ? AND his_order_no = ? AND sqdzt <= 3",
                    sourceId,
                    orderNo
            );
            return;
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_order_status_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                        "updated_at = NOW() WHERE source_id = ? AND his_order_no = ? AND sqdzt = ?",
                sourceId,
                orderNo,
                sqdzt
        );
    }

    @Scheduled(initialDelay = 45000, fixedDelay = 30000)
    public void retryPendingOrderStatusCallbacks() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, source_id, brxx_id, his_order_no, sqdzt, visit_type, retry_count " +
                        "FROM lis_interface_order_status_retry WHERE status = 'PENDING' " +
                        "AND (next_retry_time IS NULL OR next_retry_time <= NOW()) " +
                        "ORDER BY next_retry_time, id LIMIT 20"
        );
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("id")).longValue();
            int claimed = jdbcTemplate.update(
                    "UPDATE lis_interface_order_status_retry SET status = 'PROCESSING', updated_at = NOW() " +
                            "WHERE id = ? AND status = 'PENDING'",
                    id
            );
            if (claimed == 0) continue;

            Long sourceId = ((Number) row.get("source_id")).longValue();
            Integer brxxId = row.get("brxx_id") instanceof Number
                    ? ((Number) row.get("brxx_id")).intValue() : null;
            String orderNo = text(row.get("his_order_no"));
            int sqdzt = ((Number) row.get("sqdzt")).intValue();
            String visitType = text(row.get("visit_type"));
            try {
                notifyOrderStatusForSource(sourceId, brxxId, orderNo, visitType, sqdzt);
            } catch (Exception e) {
                int retryCount = row.get("retry_count") instanceof Number
                        ? ((Number) row.get("retry_count")).intValue() + 1 : 1;
                boolean exhausted = retryCount >= 10;
                LocalDateTime nextRetry = exhausted ? null
                        : LocalDateTime.now().plusSeconds(Math.min(1800, retryCount * 60L));
                jdbcTemplate.update(
                        "UPDATE lis_interface_order_status_retry SET retry_count = ?, error_message = ?, " +
                                "next_retry_time = ?, status = ?, updated_at = NOW() WHERE id = ?",
                        retryCount,
                        abbreviate(e.getMessage(), 1000),
                        nextRetry == null ? null : Timestamp.valueOf(nextRetry),
                        exhausted ? "EXHAUSTED" : "PENDING",
                        id
                );
                insertSyncLog(null, null, sourceId, "ORDER_STATUS", orderNo, "UPDATE", "FAILED",
                        "状态回写重试失败：" + e.getMessage(), Collections.emptyMap());
            }
        }
    }

    private String orderStatusText(int sqdzt) {
        if (sqdzt == 1) return "待接收";
        if (sqdzt == 2) return "已接收";
        if (sqdzt == 3) return "已完成";
        return String.valueOf(sqdzt);
    }

    private Map<String, Object> updateHisOrderStatus(Map<String, Object> source,
                                                     String orderNo,
                                                     List<Map<String, Object>> orderRows,
                                                     int sqdzt) throws Exception {
        String organizeId = text(source.get("organizeId"));
        if (!StringUtils.hasText(organizeId)) {
            throw new IllegalStateException("未配置 HIS 机构ID");
        }
        Map<String, Object> row = orderRows.isEmpty() ? Collections.emptyMap() : orderRows.get(0);
        String visitType = normalizeVisitType(pick(row, "visitType", "visit_type", "brlb"));
        boolean inpatient = "住院".equals(visitType);
        String configuredProcedure = defaultText(
                source.get(inpatient ? "inpatientStatusProcedure" : "outpatientStatusProcedure"),
                inpatient ? "listohis_Updatelsyzzt" : "listohis_Updatemzzt"
        );
        String procedureName = safeIdentifier(configuredProcedure);
        if (!procedureName.contains(".")) {
            procedureName = "dbo." + procedureName;
        }
        String fydm = pick(row, "fydm", "hospitalCode", "hospital_code", "organizeCode", "organize_code");
        String callSql = "{call " + procedureName + "(?, ?, ?, ?, ?, ?)}";

        Map<String, Object> callbackData = new LinkedHashMap<>();
        callbackData.put("orderNo", orderNo);
        callbackData.put("visitType", visitType);
        callbackData.put("procedureName", procedureName);
        callbackData.put("organizeId", organizeId);
        callbackData.put("fydm", fydm);
        callbackData.put("sqdzt", sqdzt);

        try (Connection connection = openConnection(source);
             CallableStatement statement = connection.prepareCall(callSql)) {
            statement.setQueryTimeout(Math.max(1, defaultInt(source.get("timeoutSeconds"), 10)));
            statement.setString(1, organizeId);
            statement.setString(2, orderNo);
            if (StringUtils.hasText(fydm)) {
                statement.setString(3, fydm);
            } else {
                statement.setNull(3, Types.VARCHAR);
            }
            statement.setInt(4, sqdzt);
            statement.registerOutParameter(5, Types.INTEGER);
            statement.registerOutParameter(6, Types.VARCHAR);
            statement.execute();

            int resultCode = statement.getInt(5);
            if (statement.wasNull()) {
                throw new IllegalStateException("HIS 存储过程未返回处理结果");
            }
            String resultMessage = text(statement.getString(6));
            callbackData.put("ret", resultCode);
            callbackData.put("msg", resultMessage);
            if (resultCode != 1) {
                throw new IllegalStateException("HIS 返回失败(" + resultCode + ")"
                        + (StringUtils.hasText(resultMessage) ? "：" + resultMessage : ""));
            }
        } catch (Exception e) {
            if (e instanceof IllegalStateException) throw e;
            throw new IllegalStateException("调用 " + procedureName + " 失败：" + e.getMessage(), e);
        }
        return callbackData;
    }

    private int stageOrderComboRows(Map<String, Object> source, List<String> orderNos,
                                    String batchNo, OrderComboSyncConfig config) {
        Long sourceId = ((Number) source.get("id")).longValue();
        String viewName = safeIdentifier(resolveViewName(source, "ORDER_COMBO"));
        int internalChunkSize = Math.max(1, config.orderBatchSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int start = 0; start < orderNos.size(); start += internalChunkSize) {
            int end = Math.min(orderNos.size(), start + internalChunkSize);
            List<String> chunk = orderNos.subList(start, end);
            String placeholders = chunk.stream().map(ignored -> "?").collect(java.util.stream.Collectors.joining(","));
            String sql = "SELECT * FROM " + viewName + " WHERE his_order_no IN (" + placeholders + ") " +
                    "ORDER BY his_order_no, his_order_item_no";
            rows.addAll(queryExternal(source, sql, new ArrayList<>(chunk), config.queryTimeoutSeconds));
        }
        int batchSize = Math.max(1, config.rowBatchSize);
        for (int start = 0; start < rows.size(); start += batchSize) {
            int end = Math.min(rows.size(), start + batchSize);
            List<Map<String, Object>> batch = rows.subList(start, end);
            jdbcTemplate.batchUpdate(
                    "INSERT INTO lis_interface_order_combo_stage (batch_no, source_id, order_key, his_order_no, " +
                            "his_order_item_no, his_combo_code, his_combo_name, source_update_time, source_json) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE source_json = VALUES(source_json), source_update_time = VALUES(source_update_time)",
                    batch,
                    batch.size(),
                    (ps, row) -> {
                        String key = dataKey("ORDER_COMBO", row);
                        ps.setString(1, batchNo);
                        ps.setLong(2, sourceId);
                        ps.setString(3, key);
                        ps.setString(4, pick(row, "his_order_no", "order_no", "application_no", "sqdh"));
                        ps.setString(5, pick(row, "his_order_item_no", "order_item_no", "item_no"));
                        ps.setString(6, pick(row, "his_combo_code", "combo_code", "zbdm"));
                        ps.setString(7, pick(row, "his_combo_name", "combo_name", "zbmc"));
                        ps.setTimestamp(8, timestamp(pickDateTime(row, "update_time", "updateTime")));
                        ps.setString(9, json(row));
                    }
            );
        }
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lis_interface_order_combo_stage WHERE batch_no = ?",
                Integer.class,
                batchNo
        );
    }

    private Map<String, OrderComboValidationIssue> validateStagedOrderCombos(String batchNo) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT s.his_order_no, " +
                        "COALESCE(MAX(JSON_UNQUOTE(JSON_EXTRACT(s.source_json, '$.patient_name'))), " +
                        "MAX(JSON_UNQUOTE(JSON_EXTRACT(s.source_json, '$.patientName'))), " +
                        "MAX(JSON_UNQUOTE(JSON_EXTRACT(s.source_json, '$.brxm'))), '') AS patient_name, " +
                        "COALESCE(GROUP_CONCAT(DISTINCT s.his_combo_code ORDER BY s.his_combo_code), '') AS missing_codes, " +
                        "COALESCE(GROUP_CONCAT(DISTINCT CONCAT(COALESCE(NULLIF(s.his_combo_name, ''), s.his_combo_code), " +
                        "'(', s.his_combo_code, ')') ORDER BY s.his_combo_name, s.his_combo_code SEPARATOR '、'), '') AS missing_items " +
                        "FROM lis_interface_order_combo_stage s " +
                        "LEFT JOIN bgxt_xmzh_zb z ON z.his_xmdm = s.his_combo_code COLLATE utf8mb4_unicode_ci " +
                        "AND COALESCE(z.qybz, 1) = 1 " +
                        "WHERE s.batch_no = ? AND z.zhid IS NULL GROUP BY s.his_order_no",
                batchNo
        );
        Map<String, OrderComboValidationIssue> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            OrderComboValidationIssue issue = new OrderComboValidationIssue();
            issue.patientName = defaultText(text(row.get("patient_name")), "-");
            issue.missingCodes = text(row.get("missing_codes"));
            issue.missingItems = defaultText(text(row.get("missing_items")), issue.missingCodes);
            issue.errorCode = "COMBO_NOT_MATCHED";
            issue.message = "申请单号[" + text(row.get("his_order_no")) + "] 姓名[" + issue.patientName
                    + "] 项目名称[" + issue.missingItems + "]未绑定 LIS 组合项目，整张申请单未同步";
            result.put(text(row.get("his_order_no")), issue);
        }
        return result;
    }

    private Map<String, OrderComboValidationIssue> validateStagedOrderChargeStatus(String batchNo) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT his_order_no, source_json FROM lis_interface_order_combo_stage " +
                        "WHERE batch_no = ? ORDER BY his_order_no, id",
                batchNo
        );
        Map<String, OrderComboValidationIssue> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String orderNo = text(row.get("his_order_no"));
            if (!StringUtils.hasText(orderNo)) continue;
            Map<String, Object> sourceRow;
            try {
                sourceRow = objectMapper.readValue(text(row.get("source_json")), Map.class);
            } catch (Exception e) {
                throw new IllegalStateException("读取组合项目单临时数据失败：" + e.getMessage(), e);
            }
            Object chargeStatusValue = pickObject(sourceRow, "charge_status", "chargeStatus", "sfzt", "charge_flag");
            if (isChargePaid(chargeStatusValue)) continue;
            OrderComboValidationIssue issue = result.computeIfAbsent(orderNo, ignored -> {
                OrderComboValidationIssue created = new OrderComboValidationIssue();
                created.errorCode = "CHARGE_NOT_PAID";
                created.patientName = defaultText(pick(sourceRow, "patient_name", "patientName", "brxm"), "-");
                created.missingCodes = "";
                created.missingItems = "";
                return created;
            });
            issue.message = "申请单号[" + orderNo + "] 姓名[" + issue.patientName
                    + "] 收费状态[" + chargeStatusLabel(chargeStatusValue) + "]，整张申请单未同步";
        }
        return result;
    }

    private boolean isRefundedOrderRows(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        return rows.stream().anyMatch(row -> {
            String chargeStatus = normalizeChargeStatus(
                    pickObject(row, "chargeStatus", "charge_status", "sfzt", "charge_flag"));
            String sourceStatus = text(pick(row, "status", "sourceStatus", "source_status"));
            return "2".equals(chargeStatus)
                    || "2".equals(sourceStatus)
                    || "已退费".equals(sourceStatus)
                    || "已作废".equals(sourceStatus);
        });
    }

    private int refundOrder(Long sourceId, String orderNo, List<Map<String, Object>> orderRows) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        return template.execute(status -> {
            List<Map<String, Object>> existingRows = jdbcTemplate.queryForList(
                    "SELECT source_status AS sourceStatus, charge_status AS chargeStatus " +
                            "FROM lis_interface_order_combo WHERE source_id = ? AND his_order_no = ? FOR UPDATE",
                    sourceId,
                    orderNo
            );
            boolean alreadyRefunded = !existingRows.isEmpty() && existingRows.stream().allMatch(row ->
                    "2".equals(text(row.get("sourceStatus")))
                            && "2".equals(normalizeChargeStatus(row.get("chargeStatus"))));
            if (alreadyRefunded) {
                return 0;
            }

            Map<String, Object> first = orderRows.isEmpty() ? Collections.emptyMap() : orderRows.get(0);
            LocalDateTime sourceUpdateTime = pickDateTime(first, "update_time", "updateTime");
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_combo SET source_status = '2', charge_status = '2', " +
                            "source_update_time = COALESCE(?, source_update_time), sync_time = NOW() " +
                            "WHERE source_id = ? AND his_order_no = ?",
                    timestamp(sourceUpdateTime), sourceId, orderNo
            );

            int applicationRows = jdbcTemplate.update(
                    "UPDATE bgxt_patient_application SET status = 0, updated_at = NOW() " +
                            "WHERE application_no = ?",
                    orderNo
            );
            jdbcTemplate.update(
                    "UPDATE bgxt_patient_application_item i " +
                            "JOIN bgxt_patient_application a ON a.id = i.application_id " +
                            "SET i.status_code = '已退费', i.print_barcode = 1 " +
                            "WHERE a.application_no = ?",
                    orderNo
            );
            int inpatientRows = jdbcTemplate.update(
                    "UPDATE bgxt_inpatient_application SET invalid_flag = 1, updated_at = NOW() " +
                            "WHERE application_no = ?",
                    orderNo
            );
            int sampleRows = jdbcTemplate.update(
                    "UPDATE bgxt_brxx SET sfbz = 1 WHERE bgbh = ?",
                    orderNo
            );
            jdbcTemplate.update(
                    "UPDATE bgxt_his_xm h JOIN bgxt_brxx b ON b.brxx_id = h.brxx_id " +
                            "SET h.zfbz = 1, h.zfrq = NOW() WHERE b.bgbh = ? AND COALESCE(h.zfbz, 0) = 0",
                    orderNo
            );
            jdbcTemplate.update(
                    "UPDATE bgxt_jyjg j JOIN bgxt_brxx b ON b.brxx_id = j.brxx_id " +
                            "SET j.zfbz = 1 WHERE b.bgbh = ?",
                    orderNo
            );
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_status_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                            "updated_at = NOW() WHERE source_id = ? AND his_order_no = ? AND sqdzt = 2",
                    sourceId, orderNo
            );
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                            "last_retry_time = NOW(), updated_at = NOW() " +
                            "WHERE source_id = ? AND sync_type = 'ORDER_COMBO' AND his_order_no = ?",
                    sourceId, orderNo
            );
            return Math.max(1, applicationRows + inpatientRows + sampleRows);
        });
    }

    private String buildOrderComboErrorContext(String batchNo, String orderNo) {
        try {
            List<Map<String, Object>> rows = loadStagedOrderRows(batchNo, orderNo);
            String patientName = rows.stream()
                    .map(row -> pick(row, "patientName", "patient_name", "brxm"))
                    .filter(StringUtils::hasText)
                    .findFirst()
                    .orElse("-");
            String itemNames = rows.stream()
                    .map(row -> {
                        String name = pick(row, "hisComboName", "his_combo_name", "combo_name", "zbmc");
                        String code = pick(row, "hisComboCode", "his_combo_code", "combo_code", "zbdm");
                        if (StringUtils.hasText(name) && StringUtils.hasText(code)) return name + "(" + code + ")";
                        return StringUtils.hasText(name) ? name : code;
                    })
                    .filter(StringUtils::hasText)
                    .distinct()
                    .collect(java.util.stream.Collectors.joining("、"));
            return "申请单号[" + orderNo + "] 姓名[" + patientName + "] 项目名称["
                    + defaultText(itemNames, "-") + "]";
        } catch (Exception ignored) {
            return "申请单号[" + orderNo + "] 姓名[-] 项目名称[-]";
        }
    }

    private List<String> listStagedOrderNos(String batchNo) {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT his_order_no FROM lis_interface_order_combo_stage WHERE batch_no = ? ORDER BY his_order_no",
                String.class,
                batchNo
        );
    }

    private List<Map<String, Object>> loadStagedOrderRows(String batchNo, String orderNo) {
        List<String> jsonRows = jdbcTemplate.queryForList(
                "SELECT source_json FROM lis_interface_order_combo_stage WHERE batch_no = ? AND his_order_no = ? ORDER BY id",
                String.class,
                batchNo,
                orderNo
        );
        List<Map<String, Object>> result = new ArrayList<>();
        for (String json : jsonRows) {
            try {
                result.add(objectMapper.readValue(json, Map.class));
            } catch (Exception e) {
                throw new IllegalStateException("读取组合项目单临时数据失败：" + e.getMessage(), e);
            }
        }
        return result;
    }

    private OrderCounts writeOrderComboTransaction(Long sourceId, String orderNo,
                                                   List<Map<String, Object>> orderRows) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        return template.execute(status -> {
            OrderCounts counts = new OrderCounts();
            List<String> operations = syncOrderComboOrder(sourceId, orderRows);
            counts.lastOperation = operations.isEmpty() ? "SKIP" : operations.get(operations.size() - 1);
            for (String operation : operations) {
                if ("INSERT".equals(operation)) counts.inserted++;
                else if ("UPDATE".equals(operation)) counts.updated++;
                else counts.skipped++;
            }
            return counts;
        });
    }

    private OrderComboSyncOutcome processDueOrderRetries(Map<String, Object> source,
                                                          Long taskLogId,
                                                          Long taskId,
                                                          OrderComboSyncConfig config) {
        OrderComboSyncOutcome outcome = new OrderComboSyncOutcome();
        Long sourceId = ((Number) source.get("id")).longValue();
        List<Map<String, Object>> retries = jdbcTemplate.queryForList(
                "SELECT his_order_no FROM lis_interface_order_retry " +
                        "WHERE source_id = ? AND sync_type = 'ORDER_COMBO' AND status = 'PENDING' " +
                        "AND (next_retry_time IS NULL OR next_retry_time <= NOW()) " +
                        "ORDER BY next_retry_time, id LIMIT ?",
                sourceId,
                config.orderBatchSize
        );
        List<String> orderNos = retries.stream()
                .map(row -> text(row.get("his_order_no")))
                .filter(StringUtils::hasText)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        if (orderNos.isEmpty()) return outcome;
        markOrderRetriesAttempted(sourceId, orderNos);
        OrderComboSyncOutcome retryOutcome = runOrderComboOrderNumbersInternal(source, orderNos, taskLogId, taskId,
                "RETRY", false, config);
        mergeOutcome(outcome, retryOutcome);
        return outcome;
    }

    private void markOrderRetriesAttempted(Long sourceId, List<String> orderNos) {
        if (orderNos == null || orderNos.isEmpty()) return;
        String placeholders = orderNos.stream().map(ignored -> "?").collect(java.util.stream.Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(sourceId);
        args.addAll(orderNos);
        jdbcTemplate.update(
                "UPDATE lis_interface_order_retry SET last_retry_time = NOW(), updated_at = NOW() " +
                        "WHERE source_id = ? AND sync_type = 'ORDER_COMBO' AND his_order_no IN (" + placeholders + ")",
                args.toArray()
        );
    }

    private void queueOrderRetry(Long sourceId, String orderNo, String errorCode, String errorMessage,
                                 String missingCodes, OrderComboSyncConfig config) {
        List<Integer> previousRows = jdbcTemplate.queryForList(
                "SELECT COALESCE(retry_count, 0) FROM lis_interface_order_retry " +
                        "WHERE source_id = ? AND sync_type = 'ORDER_COMBO' AND his_order_no = ? LIMIT 1",
                Integer.class,
                sourceId,
                orderNo
        );
        int retryCount = (previousRows.isEmpty() ? 0 : previousRows.get(0)) + 1;
        boolean canRetry = config.retryEnabled == 1
                && (config.maxRetryCount == 0 || retryCount < config.maxRetryCount);
        LocalDateTime nextRetry = canRetry ? LocalDateTime.now().plusSeconds(retryDelay(config, retryCount)) : null;
        jdbcTemplate.update(
                "INSERT INTO lis_interface_order_retry (source_id, sync_type, his_order_no, error_code, error_message, " +
                        "missing_codes, retry_count, next_retry_time, status) VALUES (?, 'ORDER_COMBO', ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE error_code = VALUES(error_code), error_message = VALUES(error_message), " +
                        "missing_codes = VALUES(missing_codes), retry_count = VALUES(retry_count), " +
                        "next_retry_time = VALUES(next_retry_time), status = VALUES(status), updated_at = NOW()",
                sourceId, orderNo, errorCode, abbreviate(errorMessage, 1000), abbreviate(missingCodes, 1000),
                retryCount, nextRetry == null ? null : Timestamp.valueOf(nextRetry), canRetry ? "PENDING" : "EXHAUSTED"
        );
    }

    private void resolveOrderRetry(Long sourceId, String orderNo) {
        jdbcTemplate.update(
                "UPDATE lis_interface_order_retry SET status = 'RESOLVED', last_retry_time = NOW(), " +
                        "next_retry_time = NULL, updated_at = NOW() " +
                        "WHERE source_id = ? AND sync_type = 'ORDER_COMBO' AND his_order_no = ?",
                sourceId,
                orderNo
        );
        // 旧的“同步后回写已接收”任务不再执行，改由样本核收后触发。
        jdbcTemplate.update(
                "UPDATE lis_interface_order_status_retry SET status = 'RESOLVED', next_retry_time = NULL, " +
                        "updated_at = NOW() WHERE source_id = ? AND his_order_no = ? AND sqdzt = 2",
                sourceId,
                orderNo
        );
    }

    private Map<String, Object> getSyncCursor(Long sourceId, String syncType) {
        jdbcTemplate.update(
                "INSERT IGNORE INTO lis_interface_sync_cursor (source_id, sync_type) VALUES (?, ?)",
                sourceId,
                syncType
        );
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT source_id AS sourceId, sync_type AS syncType, last_update_time AS lastUpdateTime, " +
                        "last_order_no AS lastOrderNo, locked_by AS lockedBy, lock_until AS lockUntil " +
                        "FROM lis_interface_sync_cursor WHERE source_id = ? AND sync_type = ? LIMIT 1",
                sourceId,
                syncType
        );
        return rows.isEmpty() ? Collections.emptyMap() : rows.get(0);
    }

    private boolean tryAcquireSyncLock(Long sourceId, String syncType, String owner, int lockSeconds) {
        getSyncCursor(sourceId, syncType);
        int affected = jdbcTemplate.update(
                "UPDATE lis_interface_sync_cursor SET locked_by = ?, lock_until = DATE_ADD(NOW(), INTERVAL ? SECOND) " +
                        "WHERE source_id = ? AND sync_type = ? AND (locked_by IS NULL OR locked_by = '' " +
                        "OR lock_until IS NULL OR lock_until < NOW() OR locked_by = ?)",
                owner,
                lockSeconds,
                sourceId,
                syncType,
                owner
        );
        return affected > 0;
    }

    private void releaseSyncLock(Long sourceId, String syncType, String owner) {
        jdbcTemplate.update(
                "UPDATE lis_interface_sync_cursor SET locked_by = NULL, lock_until = NULL " +
                        "WHERE source_id = ? AND sync_type = ? AND locked_by = ?",
                sourceId,
                syncType,
                owner
        );
    }

    private void updateCursorFromStage(Long sourceId, String batchNo) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT his_order_no, MAX(source_update_time) AS max_update_time FROM lis_interface_order_combo_stage " +
                        "WHERE batch_no = ? AND source_update_time IS NOT NULL GROUP BY his_order_no " +
                        "ORDER BY max_update_time DESC, his_order_no DESC LIMIT 1",
                batchNo
        );
        if (rows.isEmpty()) return;
        LocalDateTime maxUpdateTime = pickDateTime(rows.get(0), "max_update_time", "maxUpdateTime");
        if (maxUpdateTime == null) return;
        jdbcTemplate.update(
                "UPDATE lis_interface_sync_cursor SET last_update_time = ?, last_order_no = ? " +
                        "WHERE source_id = ? AND sync_type = 'ORDER_COMBO'",
                Timestamp.valueOf(maxUpdateTime),
                text(rows.get(0).get("his_order_no")),
                sourceId
        );
    }

    private void cleanupOrderComboStages(int retentionHours) {
        LocalDateTime expireBefore = LocalDateTime.now().minusHours(Math.max(1, retentionHours));
        jdbcTemplate.update(
                "DELETE FROM lis_interface_order_combo_stage WHERE created_at < ?",
                Timestamp.valueOf(expireBefore)
        );
    }

    private OrderComboSyncConfig getSyncConfig(Long sourceId, String syncType) {
        ensureDefaultSyncConfigs();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT source_id AS sourceId, sync_type AS syncType, incremental_enabled AS incrementalEnabled, " +
                        "order_batch_size AS orderBatchSize, row_batch_size AS rowBatchSize, " +
                        "query_timeout_seconds AS queryTimeoutSeconds, lock_timeout_seconds AS lockTimeoutSeconds, " +
                        "overlap_seconds AS overlapSeconds, catchup_hours AS catchupHours, " +
                        "retry_enabled AS retryEnabled, retry_intervals AS retryIntervals, " +
                        "max_retry_count AS maxRetryCount, stage_retention_hours AS stageRetentionHours " +
                        "FROM lis_interface_sync_config WHERE source_id = ? AND sync_type = ? LIMIT 1",
                sourceId,
                syncType
        );
        OrderComboSyncConfig config = new OrderComboSyncConfig();
        if (!rows.isEmpty()) {
            Map<String, Object> row = rows.get(0);
            config.incrementalEnabled = defaultInt(row.get("incrementalEnabled"), 1);
            config.orderBatchSize = boundedInt(row.get("orderBatchSize"), 200, 1, 1000);
            config.rowBatchSize = boundedInt(row.get("rowBatchSize"), 2000, 100, 20000);
            config.queryTimeoutSeconds = boundedInt(row.get("queryTimeoutSeconds"), 30, 1, 600);
            config.lockTimeoutSeconds = boundedInt(row.get("lockTimeoutSeconds"), 300, 30, 7200);
            config.overlapSeconds = boundedInt(row.get("overlapSeconds"), 60, 0, 3600);
            config.catchupHours = boundedInt(row.get("catchupHours"), 72, 1, 720);
            config.retryEnabled = defaultInt(row.get("retryEnabled"), 1);
            config.retryIntervals = text(row.get("retryIntervals"));
            config.maxRetryCount = boundedInt(row.get("maxRetryCount"), 10, 0, 100);
            config.stageRetentionHours = boundedInt(row.get("stageRetentionHours"), 24, 1, 720);
        }
        config.retryIntervalList = parseRetryIntervals(config.retryIntervals);
        return config;
    }

    private void ensureDefaultSyncConfigs() {
        jdbcTemplate.update(
                "INSERT IGNORE INTO lis_interface_sync_config (source_id, sync_type) " +
                        "SELECT d.id, t.sync_type FROM lis_interface_datasource d CROSS JOIN (" +
                        "SELECT 'COMBO' AS sync_type UNION ALL SELECT 'ITEM' UNION ALL SELECT 'USER' " +
                        "UNION ALL SELECT 'DEPT' UNION ALL SELECT 'PATIENT' UNION ALL SELECT 'ORDER_COMBO') t"
        );
    }

    private int retryDelay(OrderComboSyncConfig config, int retryCount) {
        if (config.retryIntervalList.isEmpty()) return 60;
        int index = Math.min(Math.max(0, retryCount - 1), config.retryIntervalList.size() - 1);
        return config.retryIntervalList.get(index);
    }

    private List<Integer> parseRetryIntervals(String value) {
        String text = text(value);
        if (!StringUtils.hasText(text)) text = "60,300,900,1800";
        List<Integer> result = new ArrayList<>();
        for (String item : text.split(",")) {
            Integer seconds = intValue(item);
            if (seconds != null && seconds > 0) result.add(seconds);
        }
        return result.isEmpty() ? Arrays.asList(60, 300, 900, 1800) : result;
    }

    private String normalizeRetryIntervals(Object value) {
        List<Integer> intervals = parseRetryIntervals(text(value));
        String normalized = intervals.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
        if (normalized.length() > 255) {
            throw new IllegalArgumentException("重试间隔配置过长，请减少间隔数量");
        }
        return normalized;
    }

    private void mergeOutcome(OrderComboSyncOutcome target, OrderComboSyncOutcome source) {
        if (source == null) return;
        copyStats(source.stats, target.stats);
        if (source.maxUpdateTime != null) target.maxUpdateTime = source.maxUpdateTime;
        if (StringUtils.hasText(source.message)) target.message = source.message;
    }

    private void copyStats(SyncStats source, SyncStats target) {
        target.total += source.total;
        target.inserted += source.inserted;
        target.updated += source.updated;
        target.skipped += source.skipped;
        target.failed += source.failed;
    }

    private String taskLockOwner(Long taskId) {
        return "task-" + (taskId == null ? "manual" : taskId) + "-" + Thread.currentThread().getId();
    }

    private Map<String, Object> requireOrderRetry(Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, source_id AS sourceId, sync_type AS syncType, his_order_no AS hisOrderNo, status " +
                        "FROM lis_interface_order_retry WHERE id = ? LIMIT 1",
                id
        );
        if (rows.isEmpty()) throw new IllegalArgumentException("失败重试记录不存在");
        return rows.get(0);
    }

    public Map<String, Object> syncSelectedCandidates(String syncType, Map<String, Object> data) {
        String type = normalizeSyncType(syncType);
        Long sourceId = longValue(data.get("sourceId"));
        if (sourceId == null) {
            throw new IllegalArgumentException("请选择接口数据源");
        }
        Object rawKeys = data.get("keys");
        if (!(rawKeys instanceof List<?>)) {
            throw new IllegalArgumentException("请选择需要同步的数据");
        }
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        for (Object value : (List<?>) rawKeys) {
            String key = text(value);
            if (StringUtils.hasText(key)) keys.add(key);
        }
        if (keys.isEmpty()) {
            throw new IllegalArgumentException("请选择需要同步的数据");
        }

        Map<String, Object> source = requireDataSource(sourceId);
        if ("ORDER_COMBO".equals(type)) {
            LinkedHashSet<String> orderNos = new LinkedHashSet<>();
            for (String key : keys) {
                int separator = key.indexOf('|');
                String orderNo = separator > 0 ? key.substring(0, separator) : key;
                if (StringUtils.hasText(orderNo)) orderNos.add(orderNo.trim());
            }
            if (orderNos.isEmpty()) {
                throw new IllegalArgumentException("未识别到需要同步的HIS申请单号");
            }
            return syncOrderComboOrderNumbers(sourceId, new ArrayList<>(orderNos), null, null, "MANUAL", false);
        }
        List<Map<String, Object>> sourceRows;
        try {
            sourceRows = queryExternal(source, resolveViewName(source, type), (LocalDateTime) null);
        } catch (SQLException e) {
            throw new IllegalStateException("读取 HIS 视图失败：" + e.getMessage(), e);
        }
        Map<String, Map<String, Object>> sourceByKey = new HashMap<>();
        for (Map<String, Object> row : sourceRows) {
            String key = dataKey(type, row);
            if (StringUtils.hasText(key)) sourceByKey.put(key, row);
        }

        SyncStats stats = new SyncStats();
        if ("ORDER_COMBO".equals(type)) {
            LinkedHashMap<String, LinkedHashSet<String>> selectedOrderKeys = new LinkedHashMap<>();
            for (String key : keys) {
                Map<String, Object> row = sourceByKey.get(key);
                if (row == null) {
                    stats.skipped++;
                    insertSyncLog(null, null, sourceId, type, key, "SKIP", "SUCCESS", "HIS 中未找到该数据", Collections.emptyMap());
                    continue;
                }
                String orderNo = pick(row, "his_order_no", "order_no", "application_no", "sqdh");
                if (!StringUtils.hasText(orderNo)) {
                    stats.skipped++;
                    insertSyncLog(null, null, sourceId, type, key, "SKIP", "SUCCESS", "HIS申请单号为空，无法同步", row);
                    continue;
                }
                selectedOrderKeys.computeIfAbsent(orderNo, ignored -> new LinkedHashSet<>()).add(key);
            }
            for (Map.Entry<String, LinkedHashSet<String>> entry : selectedOrderKeys.entrySet()) {
                String orderNo = entry.getKey();
                List<Map<String, Object>> orderRows = new ArrayList<>();
                for (Map<String, Object> sourceRow : sourceRows) {
                    if (orderNo.equals(pick(sourceRow, "his_order_no", "order_no", "application_no", "sqdh"))) {
                        orderRows.add(sourceRow);
                    }
                }
                stats.total += orderRows.size();
                try {
                    List<String> operations = syncOrderComboOrder(sourceId, orderRows);
                    for (int i = 0; i < orderRows.size(); i++) {
                        String operation = operations.get(i);
                        if ("INSERT".equals(operation)) stats.inserted++;
                        else if ("UPDATE".equals(operation)) stats.updated++;
                        else stats.skipped++;
                        insertSyncLog(null, null, sourceId, type, dataKey(type, orderRows.get(i)), operation,
                                "SUCCESS", "手动同步组合项目单 " + orderNo, orderRows.get(i));
                    }
                } catch (Exception e) {
                    stats.failed += orderRows.size();
                    insertSyncLog(null, null, sourceId, type, orderNo, "FAIL", "FAILED",
                            "申请单 " + orderNo + " 同步失败：" + e.getMessage(), orderRows.isEmpty() ? Collections.emptyMap() : orderRows.get(0));
                }
            }
        } else {
            stats.total = keys.size();
            for (String key : keys) {
                Map<String, Object> row = sourceByKey.get(key);
                if (row == null) {
                    stats.skipped++;
                    insertSyncLog(null, null, sourceId, type, key, "SKIP", "SUCCESS", "HIS 中未找到该数据", Collections.emptyMap());
                    continue;
                }
                try {
                    String operation = upsertMirrorRow(sourceId, type, row);
                    if ("INSERT".equals(operation)) stats.inserted++;
                    else if ("UPDATE".equals(operation)) stats.updated++;
                    else stats.skipped++;
                    insertSyncLog(null, null, sourceId, type, key, operation, "SUCCESS", "手动同步", row);
                } catch (Exception e) {
                    stats.failed++;
                    insertSyncLog(null, null, sourceId, type, key, "FAIL", "FAILED", e.getMessage(), row);
                }
            }
        }

        String message = "同步完成，新增 " + stats.inserted + " 条，修改 " + stats.updated + " 条，跳过 " + stats.skipped + " 条";
        if (stats.failed > 0) message += "，失败 " + stats.failed + " 条";
        Map<String, Object> response = result(stats.failed == 0, message);
        response.put("totalCount", stats.total);
        response.put("insertCount", stats.inserted);
        response.put("updateCount", stats.updated);
        response.put("skipCount", stats.skipped);
        response.put("failCount", stats.failed);
        return response;
    }

    public Map<String, Object> saveMirrorData(String syncType, Map<String, Object> data) {
        String type = normalizeSyncType(syncType);
        Long id = longValue(data.get("id"));
        Long sourceId = longValue(data.get("sourceId"));
        if (sourceId == null) {
            throw new IllegalArgumentException("请选择接口数据源");
        }
        Long savedId;
        switch (type) {
            case "COMBO" -> savedId = saveComboMirror(id, sourceId, data);
            case "ITEM" -> savedId = saveItemMirror(id, sourceId, data);
            case "USER" -> savedId = saveUserMirror(id, sourceId, data);
            case "DEPT" -> savedId = saveDeptMirror(id, sourceId, data);
            case "PATIENT" -> savedId = savePatientMirror(id, sourceId, data);
            case "ORDER_COMBO" -> savedId = saveOrderComboMirror(id, sourceId, data);
            default -> throw new IllegalArgumentException("不支持的同步类型");
        }
        return result(true, id == null ? "新增成功" : "修改成功", "id", savedId);
    }

    public void deleteMirrorData(String syncType, Long id) {
        String type = normalizeSyncType(syncType);
        if (id == null) throw new IllegalArgumentException("数据 ID 不能为空");
        int affected = jdbcTemplate.update("DELETE FROM " + mirrorTable(type) + " WHERE id = ?", id);
        if (affected == 0) throw new IllegalArgumentException("数据不存在或已删除");
    }

    public Map<String, Object> listTasks(int page, int pageSize) {
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lis_interface_task",
                Long.class
        );
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT t.id, t.task_name AS taskName, t.source_id AS sourceId, d.source_name AS sourceName, " +
                        "t.sync_type AS syncType, t.cron_expression AS cronExpression, t.enabled, " +
                        "t.timeout_seconds AS timeoutSeconds, " +
                        "DATE_FORMAT(t.start_time, '%Y-%m-%d %H:%i:%s') AS startTime, " +
                        "DATE_FORMAT(t.end_time, '%Y-%m-%d %H:%i:%s') AS endTime, " +
                        "DATE_FORMAT(t.last_run_time, '%Y-%m-%d %H:%i:%s') AS lastRunTime, " +
                        "t.last_status AS lastStatus, t.last_message AS lastMessage, " +
                        "DATE_FORMAT(t.last_sync_time, '%Y-%m-%d %H:%i:%s') AS lastSyncTime, " +
                        "DATE_FORMAT(t.next_run_time, '%Y-%m-%d %H:%i:%s') AS nextRunTime " +
                        "FROM lis_interface_task t LEFT JOIN lis_interface_datasource d ON d.id = t.source_id " +
                        "ORDER BY t.enabled DESC, t.id DESC LIMIT ? OFFSET ?",
                safeSize,
                (safePage - 1) * safeSize
        );
        return pageResult(list, total, safePage, safeSize);
    }

    public Map<String, Object> saveTask(Map<String, Object> data) {
        String taskName = text(data.get("taskName"));
        Long sourceId = longValue(data.get("sourceId"));
        String syncType = normalizeSyncType(text(data.get("syncType")));
        String cron = text(data.get("cronExpression"));
        if (!StringUtils.hasText(taskName)) throw new IllegalArgumentException("任务名称不能为空");
        if (sourceId == null) throw new IllegalArgumentException("请选择数据源");
        validateCron(cron);
        requireDataSource(sourceId);
        LocalDateTime startTime = parseDateTime(data.get("startTime"));
        LocalDateTime endTime = parseDateTime(data.get("endTime"));
        if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("结束时间必须晚于开始时间");
        }
        Long id = longValue(data.get("id"));
        int enabled = defaultInt(data.get("enabled"), 1);
        LocalDateTime nextRunTime = enabled == 1
                ? initialNextRunTime(cron, startTime, endTime, LocalDateTime.now())
                : null;
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_task (task_name, source_id, sync_type, cron_expression, enabled, " +
                            "timeout_seconds, start_time, end_time, next_run_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    taskName, sourceId, syncType, cron, enabled,
                    defaultInt(data.get("timeoutSeconds"), 60),
                    startTime == null ? null : Timestamp.valueOf(startTime),
                    endTime == null ? null : Timestamp.valueOf(endTime),
                    nextRunTime == null ? null : Timestamp.valueOf(nextRunTime)
            );
            id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            jdbcTemplate.update(
                    "UPDATE lis_interface_task SET task_name = ?, source_id = ?, sync_type = ?, cron_expression = ?, " +
                            "enabled = ?, timeout_seconds = ?, start_time = ?, end_time = ?, next_run_time = ? WHERE id = ?",
                    taskName, sourceId, syncType, cron, enabled,
                    defaultInt(data.get("timeoutSeconds"), 60),
                    startTime == null ? null : Timestamp.valueOf(startTime),
                    endTime == null ? null : Timestamp.valueOf(endTime),
                    nextRunTime == null ? null : Timestamp.valueOf(nextRunTime), id
            );
        }
        return result(true, "保存成功", "id", id);
    }

    public Map<String, Object> toggleTask(Long id, boolean enabled) {
        Map<String, Object> task = requireTask(id);
        LocalDateTime startTime = dateTimeValue(task.get("startTime"));
        LocalDateTime endTime = dateTimeValue(task.get("endTime"));
        LocalDateTime nextRun = enabled
                ? initialNextRunTime(text(task.get("cronExpression")), startTime, endTime, LocalDateTime.now())
                : null;
        if (enabled && nextRun == null) {
            throw new IllegalArgumentException("任务结束时间已过，无法启用");
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_task SET enabled = ?, next_run_time = ? WHERE id = ?",
                enabled ? 1 : 0,
                nextRun == null ? null : Timestamp.valueOf(nextRun),
                id
        );
        return result(true, enabled ? "任务已启用" : "任务已停用");
    }

    public void deleteTask(Long id) {
        jdbcTemplate.update("DELETE FROM lis_interface_task WHERE id = ?", id);
    }

    public Map<String, Object> runTask(Long id, String triggerType) {
        return executeTask(id, StringUtils.hasText(triggerType) ? triggerType : "MANUAL");
    }

    @Scheduled(initialDelay = 30000, fixedDelay = 30000)
    public void executeDueTasks() {
        List<Map<String, Object>> dueTasks = jdbcTemplate.queryForList(
                "SELECT id FROM lis_interface_task WHERE enabled = 1 AND next_run_time IS NOT NULL " +
                        "AND (start_time IS NULL OR start_time <= NOW()) " +
                        "AND (end_time IS NULL OR end_time >= NOW()) " +
                        "AND next_run_time <= NOW() ORDER BY next_run_time, id LIMIT 20"
        );
        for (Map<String, Object> row : dueTasks) {
            Long id = ((Number) row.get("id")).longValue();
            try {
                executeTask(id, "SCHEDULED");
            } catch (Exception e) {
                log.error("接口定时任务执行失败: {}", id, e);
            }
        }
    }

    private Map<String, Object> executeTask(Long id, String triggerType) {
        Map<String, Object> task = requireTask(id);
        if (!runningTasks.add(id)) {
            return result(false, "任务正在执行中，请稍后重试");
        }
        long startMs = System.currentTimeMillis();
        LocalDateTime startedAt = LocalDateTime.now();
        KeyHolder logKey = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO lis_interface_task_log (task_id, task_name, source_id, sync_type, trigger_type, start_time, status) " +
                            "VALUES (?, ?, ?, ?, ?, ?, 'RUNNING')",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, id);
            ps.setString(2, text(task.get("taskName")));
            ps.setLong(3, ((Number) task.get("sourceId")).longValue());
            ps.setString(4, text(task.get("syncType")));
            ps.setString(5, triggerType);
            ps.setTimestamp(6, Timestamp.valueOf(startedAt));
            return ps;
        }, logKey);
        Long taskLogId = logKey.getKey() == null ? null : logKey.getKey().longValue();

        SyncStats stats = new SyncStats();
        String status = "SUCCESS";
        String message = "同步完成";
        LocalDateTime maxUpdateTime = null;
        try {
            Long sourceId = ((Number) task.get("sourceId")).longValue();
            Map<String, Object> source = requireDataSource(sourceId);
            String syncType = normalizeSyncType(text(task.get("syncType")));
            String viewName = resolveViewName(source, syncType);
            LocalDateTime lastSyncTime = task.get("lastSyncTime") instanceof LocalDateTime
                    ? (LocalDateTime) task.get("lastSyncTime")
                    : null;
            List<Map<String, Object>> rows = "ORDER_COMBO".equals(syncType)
                    ? Collections.emptyList()
                    : queryExternal(source, viewName, lastSyncTime);
            if ("ORDER_COMBO".equals(syncType)) {
                OrderComboSyncOutcome outcome = syncOrderComboScheduled(source, taskLogId, id);
                copyStats(outcome.stats, stats);
                maxUpdateTime = outcome.maxUpdateTime;
                message = outcome.message;
                if (stats.failed > 0) status = "PARTIAL";
            } else {
                stats.total = rows.size();
                for (Map<String, Object> row : rows) {
                    String dataKey = dataKey(syncType, row);
                    try {
                        String operation = upsertMirrorRow(sourceId, syncType, row);
                        if ("INSERT".equals(operation)) stats.inserted++;
                        else if ("UPDATE".equals(operation)) stats.updated++;
                        else stats.skipped++;
                        LocalDateTime updateTime = pickDateTime(row, "update_time");
                        if (updateTime != null && (maxUpdateTime == null || updateTime.isAfter(maxUpdateTime))) {
                            maxUpdateTime = updateTime;
                        }
                        insertSyncLog(taskLogId, id, sourceId, syncType, dataKey, operation, "SUCCESS", "", row);
                    } catch (Exception rowError) {
                        stats.failed++;
                        insertSyncLog(taskLogId, id, sourceId, syncType, dataKey, "FAIL", "FAILED", rowError.getMessage(), row);
                    }
                }
            }
            if (stats.failed > 0 && !"ORDER_COMBO".equals(syncType)) {
                status = "PARTIAL";
                message = "同步完成，失败 " + stats.failed + " 条";
                maxUpdateTime = null;
            }
        } catch (Exception e) {
            status = "FAILED";
            message = e.getMessage();
            log.error("接口任务执行失败: {}", id, e);
        } finally {
            runningTasks.remove(id);
            long duration = System.currentTimeMillis() - startMs;
            jdbcTemplate.update(
                    "UPDATE lis_interface_task_log SET end_time = NOW(), duration_ms = ?, status = ?, total_count = ?, " +
                            "insert_count = ?, update_count = ?, skip_count = ?, fail_count = ?, message = ? WHERE id = ?",
                    duration, status, stats.total, stats.inserted, stats.updated, stats.skipped, stats.failed,
                    abbreviate(message, 1000), taskLogId
            );
            LocalDateTime nextRun = null;
            LocalDateTime lastSync = maxUpdateTime;
            if (lastSync == null && "SUCCESS".equals(status)) lastSync = startedAt;
            if (defaultInt(task.get("enabled"), 0) == 1) {
                try {
                    nextRun = initialNextRunTime(
                            text(task.get("cronExpression")),
                            dateTimeValue(task.get("startTime")),
                            dateTimeValue(task.get("endTime")),
                            LocalDateTime.now()
                    );
                } catch (Exception ignored) {
                }
            }
            jdbcTemplate.update(
                    "UPDATE lis_interface_task SET last_run_time = NOW(), last_status = ?, last_message = ?, " +
                            "last_sync_time = COALESCE(?, last_sync_time), next_run_time = ? WHERE id = ?",
                    status, abbreviate(message, 1000),
                    lastSync == null ? null : Timestamp.valueOf(lastSync),
                    nextRun == null ? null : Timestamp.valueOf(nextRun),
                    id
            );
        }
        Map<String, Object> response = result("FAILED".equals(status) ? false : true, message);
        response.put("status", status);
        response.put("totalCount", stats.total);
        response.put("insertCount", stats.inserted);
        response.put("updateCount", stats.updated);
        response.put("skipCount", stats.skipped);
        response.put("failCount", stats.failed);
        return response;
    }

    public Map<String, Object> listTaskLogs(String startTime, String endTime, String status,
                                            String syncType, int page, int pageSize) {
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        StringBuilder where = new StringBuilder(
                " FROM lis_interface_task_log l " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = l.source_id WHERE 1 = 1"
        );
        List<Object> args = new ArrayList<>();
        appendLogFilters(where, args, "l", "l.start_time", startTime, endTime, status, syncType);
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + where,
                Long.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT l.id, l.task_id AS taskId, l.task_name AS taskName, l.source_id AS sourceId, " +
                        "d.source_name AS sourceName, l.sync_type AS syncType, " +
                        "l.trigger_type AS triggerType, DATE_FORMAT(l.start_time, '%Y-%m-%d %H:%i:%s') AS startTime, " +
                        "DATE_FORMAT(l.end_time, '%Y-%m-%d %H:%i:%s') AS endTime, l.duration_ms AS durationMs, l.status, " +
                        "l.total_count AS totalCount, l.insert_count AS insertCount, l.update_count AS updateCount, " +
                        "l.skip_count AS skipCount, l.fail_count AS failCount, l.message" + where +
                        " ORDER BY l.start_time DESC, l.id DESC LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        return pageResult(list, total, safePage, safeSize);
    }

    public Map<String, Object> listSyncLogs(String startTime, String endTime, String status,
                                            String syncType, String keyword, int page, int pageSize) {
        int safePage = normalizePage(page);
        int safeSize = normalizePageSize(pageSize);
        StringBuilder where = new StringBuilder(
                " FROM lis_interface_sync_log l " +
                        "LEFT JOIN lis_interface_datasource d ON d.id = l.source_id WHERE 1 = 1"
        );
        List<Object> args = new ArrayList<>();
        appendLogFilters(where, args, "l", "l.created_at", startTime, endTime, status, syncType);
        if (StringUtils.hasText(keyword)) {
            where.append(" AND (l.data_key LIKE ? OR COALESCE(l.message, '') LIKE ?)");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + where,
                Long.class,
                args.toArray()
        );
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add((safePage - 1) * safeSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
                "SELECT l.id, l.task_log_id AS taskLogId, l.task_id AS taskId, l.source_id AS sourceId, " +
                        "d.source_name AS sourceName, l.sync_type AS syncType, " +
                        "l.data_key AS dataKey, l.operation_type AS operationType, l.status, l.message, " +
                        "l.data_json AS dataJson, DATE_FORMAT(l.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt" +
                        where + " ORDER BY l.created_at DESC, l.id DESC LIMIT ? OFFSET ?",
                listArgs.toArray()
        );
        return pageResult(list, total, safePage, safeSize);
    }

    private void appendLogFilters(StringBuilder sql, List<Object> args, String alias, String timeColumn,
                                 String startTime, String endTime, String status, String syncType) {
        if (StringUtils.hasText(startTime)) {
            sql.append(" AND ").append(timeColumn).append(" >= ?");
            args.add(startTime);
        }
        if (StringUtils.hasText(endTime)) {
            sql.append(" AND ").append(timeColumn).append(" <= ?");
            args.add(endTime);
        }
        if (StringUtils.hasText(status)) {
            sql.append(" AND ").append(alias).append(".status = ?");
            args.add(status);
        }
        if (StringUtils.hasText(syncType)) {
            sql.append(" AND ").append(alias).append(".sync_type = ?");
            args.add(syncType);
        }
    }

    private List<Map<String, Object>> queryExternal(Map<String, Object> source, String viewName, LocalDateTime lastSyncTime) throws SQLException {
        String sql = "SELECT * FROM " + safeIdentifier(viewName);
        List<Object> args = new ArrayList<>();
        if (lastSyncTime != null) {
            sql += " WHERE update_time > ?";
            args.add(Timestamp.valueOf(lastSyncTime));
        }
        sql += " ORDER BY update_time";
        return queryExternal(source, sql, args);
    }

    private List<Map<String, Object>> queryExternal(Map<String, Object> source, String sql, List<?> args) {
        return queryExternal(source, sql, args, null);
    }

    private List<Map<String, Object>> queryExternal(Map<String, Object> source, String sql, List<?> args,
                                                    Integer queryTimeoutSeconds) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection connection = openConnection(source);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            if (queryTimeoutSeconds != null && queryTimeoutSeconds > 0) {
                ps.setQueryTimeout(queryTimeoutSeconds);
            }
            for (int i = 0; i < args.size(); i++) {
                ps.setObject(i + 1, args.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData metadata = rs.getMetaData();
                int columnCount = metadata.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        String column = metadata.getColumnLabel(i).toLowerCase(Locale.ROOT);
                        row.put(column, normalizeJdbcValue(rs.getObject(i)));
                    }
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("读取 HIS 视图失败：" + e.getMessage(), e);
        }
        return rows;
    }

    private Connection openConnection(Map<String, Object> source) throws Exception {
        String dbType = defaultText(source.get("dbType"), "SQLSERVER").toUpperCase(Locale.ROOT);
        String host = text(source.get("host"));
        if (!StringUtils.hasText(host)) throw new IllegalArgumentException("数据源 IP 不能为空");
        Integer port = intValue(source.get("port"));
        String database = text(source.get("databaseName"));
        String instance = text(source.get("instanceName"));
        String url;
        String driver;
        if ("MYSQL".equals(dbType)) {
            int p = port == null ? 3306 : port;
            url = "jdbc:mysql://" + host + ":" + p + "/" + database +
                    "?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
            driver = "com.mysql.cj.jdbc.Driver";
        } else {
            StringBuilder builder = new StringBuilder("jdbc:sqlserver://").append(host);
            if (port != null) builder.append(":").append(port);
            builder.append(";databaseName=").append(database)
                    .append(";encrypt=false;trustServerCertificate=true;loginTimeout=")
                    .append(defaultInt(source.get("timeoutSeconds"), 10));
            if (StringUtils.hasText(instance)) builder.append(";instanceName=").append(instance);
            url = builder.toString();
            driver = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        }
        Class.forName(driver);
        return DriverManager.getConnection(url, text(source.get("username")), text(source.get("password")));
    }

    private String upsertMirrorRow(Long sourceId, String syncType, Map<String, Object> row) {
        return switch (syncType) {
            case "COMBO" -> upsertCombo(sourceId, row);
            case "ITEM" -> upsertItem(sourceId, row);
            case "USER" -> upsertUser(sourceId, row);
            case "DEPT" -> upsertDept(sourceId, row);
            case "PATIENT" -> upsertPatient(sourceId, row);
            case "ORDER_COMBO" -> upsertOrderCombo(sourceId, row, null);
            default -> "SKIP";
        };
    }

    private String upsertCombo(Long sourceId, Map<String, Object> row) {
        String code = pick(row, "his_combo_code", "combo_code", "zbdm");
        if (!StringUtils.hasText(code)) return "SKIP";
        String name = pick(row, "his_combo_name", "combo_name", "zbmc");
        BigDecimal amount = pickDecimal(row, "amount", "je", "price");
        LocalDateTime updateTime = pickDateTime(row, "update_time");
        int exists = count("SELECT COUNT(*) FROM lis_interface_combo WHERE source_id = ? AND his_combo_code = ?", sourceId, code);
        if (exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_combo (source_id, his_combo_code, his_combo_name, amount, " +
                            "source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, code, name, amount, timestamp(updateTime), json(row)
            );
            return "INSERT";
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_combo SET his_combo_name = ?, amount = ?, source_update_time = ?, " +
                        "sync_time = NOW(), extra_json = ? WHERE source_id = ? AND his_combo_code = ?",
                name, amount, timestamp(updateTime), json(row), sourceId, code
        );
        return "UPDATE";
    }

    private String upsertItem(Long sourceId, Map<String, Object> row) {
        String code = pick(row, "his_item_code", "item_code", "xmdm");
        if (!StringUtils.hasText(code)) return "SKIP";
        String name = pick(row, "his_item_name", "item_name", "xmmc");
        String comboCode = pick(row, "his_combo_code", "combo_code", "zbdm");
        String unit = pick(row, "unit", "xmdw");
        LocalDateTime updateTime = pickDateTime(row, "update_time");
        int exists = count("SELECT COUNT(*) FROM lis_interface_item WHERE source_id = ? AND his_item_code = ?", sourceId, code);
        if (exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_item (source_id, his_item_code, his_item_name, his_combo_code, unit, " +
                            "source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, code, name, comboCode, unit, timestamp(updateTime), json(row)
            );
            return "INSERT";
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_item SET his_item_name = ?, his_combo_code = ?, unit = ?, source_update_time = ?, " +
                        "sync_time = NOW(), extra_json = ? WHERE source_id = ? AND his_item_code = ?",
                name, comboCode, unit, timestamp(updateTime), json(row), sourceId, code
        );
        return "UPDATE";
    }

    private String upsertUser(Long sourceId, Map<String, Object> row) {
        String code = pick(row, "his_user_code", "user_code", "czydm");
        if (!StringUtils.hasText(code)) return "SKIP";
        String userAccount = pick(row, "user_account", "userAccount", "czydm");
        String name = pick(row, "his_user_name", "user_name", "czyxm");
        String deptCode = pick(row, "his_dept_code", "dept_code", "ksdm");
        String deptName = pick(row, "his_dept_name", "dept_name", "ksmc");
        String pinyinCode = pick(row, "pinyin_code", "pinyinCode", "pym");
        String titleCode = pick(row, "title_code", "titleCode", "zcdm");
        String workgroupCode = pick(row, "workgroup_code", "workgroupCode", "gzzdm");
        String idCardNo = pick(row, "id_card_no", "idCardNo", "czysfzhm");
        int doctorFlag = boolValue(pick(row, "doctor_flag", "doctorFlag", "ysbz"));
        int operatorFlag = boolValue(pick(row, "operator_flag", "operatorFlag", "czybz"));
        int enabled = row.containsKey("enabled") ? boolValue(row.get("enabled")) : 1;
        LocalDateTime updateTime = pickDateTime(row, "update_time");
        int exists = count("SELECT COUNT(*) FROM lis_interface_user WHERE source_id = ? AND his_user_code = ?", sourceId, code);
        if (exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_user (source_id, his_user_code, user_account, his_user_name, his_dept_code, " +
                            "his_dept_name, pinyin_code, title_code, workgroup_code, id_card_no, doctor_flag, operator_flag, " +
                            "enabled, source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, code, userAccount, name, deptCode, deptName, pinyinCode, titleCode, workgroupCode,
                    idCardNo, doctorFlag, operatorFlag, enabled, timestamp(updateTime), json(row)
            );
            return "INSERT";
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_user SET user_account = ?, his_user_name = ?, his_dept_code = ?, his_dept_name = ?, " +
                        "pinyin_code = ?, title_code = ?, workgroup_code = ?, id_card_no = ?, doctor_flag = ?, operator_flag = ?, " +
                        "enabled = ?, source_update_time = ?, sync_time = NOW(), extra_json = ? WHERE source_id = ? AND his_user_code = ?",
                userAccount, name, deptCode, deptName, pinyinCode, titleCode, workgroupCode, idCardNo,
                doctorFlag, operatorFlag, enabled, timestamp(updateTime), json(row), sourceId, code
        );
        return "UPDATE";
    }

    private String upsertDept(Long sourceId, Map<String, Object> row) {
        String code = pick(row, "his_dept_code", "dept_code", "ksdm");
        if (!StringUtils.hasText(code)) return "SKIP";
        String name = pick(row, "his_dept_name", "dept_name", "ksmc");
        String pinyinCode = pick(row, "pinyin_code", "pinyinCode", "pym");
        String deptTypeCode = pick(row, "dept_type_code", "deptTypeCode", "ksxz");
        String deptTypeName = pick(row, "dept_type_name", "deptTypeName");
        int centerFlag = boolValue(pick(row, "center_flag", "centerFlag", "zxbz"));
        int enabled = row.containsKey("enabled") ? boolValue(row.get("enabled")) : 1;
        LocalDateTime updateTime = pickDateTime(row, "update_time");
        int exists = count("SELECT COUNT(*) FROM lis_interface_dept WHERE source_id = ? AND his_dept_code = ?", sourceId, code);
        if (exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_dept (source_id, his_dept_code, his_dept_name, pinyin_code, dept_type_code, " +
                            "dept_type_name, center_flag, enabled, source_update_time, sync_time, extra_json) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, code, name, pinyinCode, deptTypeCode, deptTypeName, centerFlag, enabled,
                    timestamp(updateTime), json(row)
            );
            return "INSERT";
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_dept SET his_dept_name = ?, pinyin_code = ?, dept_type_code = ?, dept_type_name = ?, " +
                        "center_flag = ?, enabled = ?, source_update_time = ?, sync_time = NOW(), extra_json = ? " +
                        "WHERE source_id = ? AND his_dept_code = ?",
                name, pinyinCode, deptTypeCode, deptTypeName, centerFlag, enabled,
                timestamp(updateTime), json(row), sourceId, code
        );
        return "UPDATE";
    }

    private String upsertPatient(Long sourceId, Map<String, Object> row) {
        String code = pick(row, "his_patient_id", "patient_id", "brbh", "yzh");
        if (!StringUtils.hasText(code)) return "SKIP";
        String name = pick(row, "patient_name", "brxm", "name");
        String sex = pick(row, "patient_sex", "brxb", "sex");
        String age = pick(row, "patient_age", "brnl", "age");
        LocalDateTime updateTime = pickDateTime(row, "update_time");
        int exists = count("SELECT COUNT(*) FROM lis_interface_patient WHERE source_id = ? AND his_patient_id = ?", sourceId, code);
        if (exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_patient (source_id, his_patient_id, patient_name, patient_sex, patient_age, " +
                            "source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, code, name, sex, age, timestamp(updateTime), json(row)
            );
            return "INSERT";
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_patient SET patient_name = ?, patient_sex = ?, patient_age = ?, source_update_time = ?, " +
                        "sync_time = NOW(), extra_json = ? WHERE source_id = ? AND his_patient_id = ?",
                name, sex, age, timestamp(updateTime), json(row), sourceId, code
        );
        return "UPDATE";
    }

    private List<String> syncOrderComboOrder(Long sourceId, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) return Collections.emptyList();
        String orderNo = pick(rows.get(0), "his_order_no", "order_no", "application_no", "sqdh");
        OrderComboValidationIssue chargeIssue = validateOrderChargeStatus(orderNo, rows);
        if (chargeIssue != null) {
            throw new IllegalArgumentException(chargeIssue.message);
        }
        LinkedHashSet<String> missingCodes = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            String comboCode = pick(row, "his_combo_code", "combo_code", "zbdm");
            if (!StringUtils.hasText(comboCode) || findLisComboByHisCode(comboCode) == null) {
                missingCodes.add(StringUtils.hasText(comboCode) ? comboCode : "（空编码）");
            }
        }
        if (!missingCodes.isEmpty()) {
            throw new IllegalArgumentException("HIS组合编码 " + String.join("、", missingCodes)
                    + " 未匹配到 LIS 组合项目，整张申请单 " + orderNo + " 未同步");
        }
        List<String> operations = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            operations.add(upsertOrderCombo(sourceId, row, null));
        }
        return operations;
    }

    private OrderComboValidationIssue validateOrderChargeStatus(String orderNo, List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            Object chargeStatusValue = pickObject(row, "charge_status", "chargeStatus", "sfzt", "charge_flag");
            if (isChargePaid(chargeStatusValue)) continue;
            OrderComboValidationIssue issue = new OrderComboValidationIssue();
            issue.errorCode = "CHARGE_NOT_PAID";
            issue.patientName = defaultText(pick(row, "patient_name", "patientName", "brxm"), "-");
            issue.missingCodes = "";
            issue.missingItems = "";
            issue.message = "申请单号[" + orderNo + "] 姓名[" + issue.patientName
                    + "] 收费状态[" + chargeStatusLabel(chargeStatusValue) + "]，整张申请单未同步";
            return issue;
        }
        return null;
    }

    private String upsertOrderCombo(Long sourceId, Map<String, Object> row, Long mirrorId) {
        String orderNo = pick(row, "hisOrderNo", "his_order_no", "orderNo", "applicationNo", "sqdh");
        String orderItemNo = pick(row, "hisOrderItemNo", "his_order_item_no", "orderItemNo", "itemNo");
        String comboCode = pick(row, "hisComboCode", "his_combo_code", "comboCode", "zbdm");
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(comboCode)) return "SKIP";
        String orderKey = orderComboKey(orderNo, orderItemNo, comboCode);
        String chargeStatus = normalizeChargeStatus(pickObject(row, "chargeStatus", "charge_status", "sfzt", "charge_flag"));
        if (!"1".equals(chargeStatus)) {
            throw new IllegalArgumentException("申请单号[" + orderNo + "]收费状态["
                    + chargeStatusLabel(chargeStatus) + "]，未收费不能同步到 LIS");
        }
        Map<String, Object> lisCombo = requireLisComboByHisCode(comboCode);

        String comboName = pick(row, "hisComboName", "his_combo_name", "comboName", "zbmc");
        String patientId = pick(row, "patientId", "patient_id", "brbh", "yzh");
        String patientName = pick(row, "patientName", "patient_name", "brxm", "name");
        String gender = pick(row, "gender", "patientSex", "patient_sex", "brxb", "sex");
        String age = pick(row, "age", "patientAge", "patient_age", "brnl");
        String ageUnit = pick(row, "ageUnit", "age_unit", "nllx");
        String visitType = normalizeVisitType(pick(row, "visitType", "visit_type", "brlb"));
        String visitNo = pick(row, "visitNo", "visit_no", "jzhm");
        String outpatientNo = pick(row, "outpatientNo", "outpatient_no", "mzh");
        String inpatientNo = pick(row, "inpatientNo", "inpatient_no", "zyh");
        String bedNo = pick(row, "bedNo", "bed_no", "brch");
        String deptCode = pick(row, "deptCode", "dept_code", "ksdm");
        String deptName = pick(row, "deptName", "dept_name", "ksmc");
        String doctorCode = pick(row, "doctorCode", "doctor_code", "sjys");
        String doctorName = pick(row, "doctorName", "doctor_name");
        String specimenTypeCode = defaultText(pick(row, "specimenTypeCode", "specimen_type_code", "bbzl"),
                text(lisCombo.get("specimenTypeCode")));
        String specimenType = defaultText(pick(row, "specimenType", "specimen_type", "bmsm"),
                defaultText(lisCombo.get("specimenTypeName"), specimenTypeCode));
        String containerType = defaultText(pick(row, "containerType", "container_type", "cjyq"),
                text(lisCombo.get("containerType")));
        int urgency = normalizeUrgency(pick(row, "urgency", "urgent", "syqk"));
        BigDecimal amount = pickDecimal(row, "amount", "je", "price", "sfbz");
        if (amount == null) amount = pickDecimal(lisCombo, "amount", "sfbz");
        if (amount == null) amount = BigDecimal.ZERO;
        LocalDateTime applicationTime = pickDateTime(row, "applicationTime", "application_time", "jyrq");
        if (applicationTime == null) applicationTime = pickDateTime(row, "update_time");
        if (applicationTime == null) applicationTime = LocalDateTime.now();
        LocalDateTime sourceUpdateTime = pickDateTime(row, "update_time", "updateTime");
        String sourceStatus = pick(row, "status", "sourceStatus", "source_status");
        boolean invalid = isInvalidStatus(sourceStatus);
        Long lisComboId = longValue(lisCombo.get("lisComboId"));
        String lisComboName = text(lisCombo.get("lisComboName"));

        int exists = mirrorId == null
                ? count("SELECT COUNT(*) FROM lis_interface_order_combo WHERE source_id = ? AND order_key = ?",
                sourceId, orderKey)
                : 1;
        if (mirrorId == null && exists > 0) {
            mirrorId = jdbcTemplate.queryForObject(
                    "SELECT id FROM lis_interface_order_combo WHERE source_id = ? AND order_key = ? LIMIT 1",
                    Long.class, sourceId, orderKey);
        }
        if (mirrorId != null) {
            Map<String, Object> existing = jdbcTemplate.queryForMap(
                    "SELECT * FROM lis_interface_order_combo WHERE id = ? LIMIT 1",
                    mirrorId
            );
            boolean unchanged = !orderComboChanged(row, existing)
                    && Objects.equals(longValue(existing.get("lis_combo_id")), lisComboId)
                    && text(existing.get("lis_combo_name")).equals(lisComboName);
            if (unchanged) {
                return "SKIP";
            }
        }
        if (mirrorId == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_order_combo (source_id, order_key, his_order_no, his_order_item_no, " +
                            "his_combo_code, his_combo_name, lis_combo_id, lis_combo_name, patient_id, patient_name, " +
                            "gender, age, age_unit, visit_type, visit_no, outpatient_no, inpatient_no, bed_no, " +
                            "dept_code, dept_name, doctor_code, doctor_name, specimen_type_code, specimen_type, " +
                            "container_type, urgency, amount, application_time, source_status, charge_status, source_update_time, " +
                            "sync_time, extra_json) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?)",
                    sourceId, orderKey, orderNo, orderItemNo, comboCode, comboName, lisComboId, lisComboName,
                    patientId, patientName, gender, age, ageUnit, visitType, visitNo, outpatientNo, inpatientNo,
                    bedNo, deptCode, deptName, doctorCode, doctorName, specimenTypeCode, specimenType,
                    containerType, urgency, amount, timestamp(applicationTime), sourceStatus, chargeStatus,
                    timestamp(sourceUpdateTime), json(row)
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE lis_interface_order_combo SET source_id = ?, order_key = ?, his_order_no = ?, " +
                            "his_order_item_no = ?, his_combo_code = ?, his_combo_name = ?, lis_combo_id = ?, " +
                            "lis_combo_name = ?, patient_id = ?, patient_name = ?, gender = ?, age = ?, age_unit = ?, " +
                            "visit_type = ?, visit_no = ?, outpatient_no = ?, inpatient_no = ?, bed_no = ?, dept_code = ?, " +
                            "dept_name = ?, doctor_code = ?, doctor_name = ?, specimen_type_code = ?, specimen_type = ?, " +
                            "container_type = ?, urgency = ?, amount = ?, application_time = ?, source_status = ?, charge_status = ?, " +
                            "source_update_time = ?, sync_time = NOW(), extra_json = ? WHERE id = ?",
                    sourceId, orderKey, orderNo, orderItemNo, comboCode, comboName, lisComboId, lisComboName,
                    patientId, patientName, gender, age, ageUnit, visitType, visitNo, outpatientNo, inpatientNo,
                    bedNo, deptCode, deptName, doctorCode, doctorName, specimenTypeCode, specimenType,
                    containerType, urgency, amount, timestamp(applicationTime), sourceStatus, chargeStatus,
                    timestamp(sourceUpdateTime), json(row), mirrorId
            );
        }

        if ("住院".equals(visitType)) {
            upsertInpatientOrder(sourceId, orderNo, orderItemNo, patientId, visitNo, patientName, bedNo, gender,
                    age, ageUnit, specimenTypeCode, specimenType, containerType, deptCode, deptName, doctorCode,
                    doctorName, applicationTime, urgency, invalid, lisComboId, lisComboName, lisCombo, amount,
                    sourceStatus);
        } else {
            upsertOutpatientOrder(sourceId, orderNo, orderItemNo, patientId, visitNo, patientName, gender, age,
                    outpatientNo, inpatientNo, applicationTime, urgency, invalid, lisComboId, lisComboName,
                    specimenType, lisCombo, amount, sourceStatus);
        }
        return exists == 0 ? "INSERT" : "UPDATE";
    }

    private void upsertOutpatientOrder(Long sourceId, String orderNo, String orderItemNo, String patientId,
                                       String visitNo, String patientName, String gender, String age,
                                       String outpatientNo, String inpatientNo, LocalDateTime applicationTime,
                                       int urgency, boolean invalid, Long lisComboId, String lisComboName,
                                       String specimenType, Map<String, Object> lisCombo, BigDecimal amount,
                                       String sourceStatus) {
        jdbcTemplate.update(
                "INSERT INTO bgxt_patient_application (application_no, visit_type, patient_name, gender, age, " +
                        "patient_id, visit_no, outpatient_no, inpatient_no, application_time, status, created_at, updated_at) " +
                        "VALUES (?, '门诊', ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                        "ON DUPLICATE KEY UPDATE patient_name = VALUES(patient_name), gender = VALUES(gender), " +
                        "age = VALUES(age), patient_id = COALESCE(NULLIF(VALUES(patient_id), ''), patient_id), " +
                        "visit_no = COALESCE(NULLIF(VALUES(visit_no), ''), visit_no), " +
                        "outpatient_no = COALESCE(VALUES(outpatient_no), outpatient_no), " +
                        "inpatient_no = COALESCE(VALUES(inpatient_no), inpatient_no), " +
                        "application_time = COALESCE(VALUES(application_time), application_time), " +
                        "status = VALUES(status), updated_at = NOW()",
                orderNo, patientName, gender, age, patientId, visitNo, outpatientNo, inpatientNo,
                timestamp(applicationTime), invalid ? 0 : 1
        );
        Long applicationId = jdbcTemplate.queryForObject(
                "SELECT id FROM bgxt_patient_application WHERE application_no = ? LIMIT 1", Long.class, orderNo);
        if (applicationId == null || lisComboId == null) return;
        String statusCode = invalid ? "已作废" : "待采样";
        int printBarcode = invalid ? 1 : 0;
        List<Long> itemIds;
        if (StringUtils.hasText(orderItemNo)) {
            itemIds = jdbcTemplate.queryForList(
                    "SELECT id FROM bgxt_patient_application_item WHERE application_id = ? AND his_order_item_no = ? ORDER BY id LIMIT 1",
                    Long.class, applicationId, orderItemNo);
        } else {
            itemIds = jdbcTemplate.queryForList(
                    "SELECT id FROM bgxt_patient_application_item WHERE application_id = ? AND combo_id = ? ORDER BY id LIMIT 1",
                    Long.class, applicationId, lisComboId.intValue());
        }
        if (itemIds.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO bgxt_patient_application_item (application_id, his_order_item_no, combo_id, project_name, specimen_type, " +
                            "urgent, project_code, status_code, category, amount, print_barcode, created_at) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())",
                    applicationId, orderItemNo, lisComboId.intValue(), lisComboName, specimenType, urgency,
                    pick(lisCombo, "hisComboCode"), statusCode, pick(lisCombo, "category"), amount, printBarcode
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE bgxt_patient_application_item SET his_order_item_no = COALESCE(?, his_order_item_no), " +
                            "project_name = ?, specimen_type = ?, urgent = ?, " +
                            "project_code = ?, status_code = CASE WHEN COALESCE(print_barcode, 0) = 1 THEN status_code ELSE ? END, " +
                            "category = ?, amount = ?, print_barcode = CASE WHEN COALESCE(print_barcode, 0) = 1 THEN 1 ELSE ? END " +
                            "WHERE id = ?",
                    orderItemNo, lisComboName, specimenType, urgency, pick(lisCombo, "hisComboCode"), statusCode,
                    pick(lisCombo, "category"), amount, printBarcode, itemIds.get(0)
            );
        }
    }

    private void upsertInpatientOrder(Long sourceId, String orderNo, String orderItemNo, String patientId,
                                      String visitNo, String patientName, String bedNo, String gender, String age,
                                      String ageUnit, String specimenTypeCode, String specimenType,
                                      String containerType, String deptCode, String deptName, String doctorCode,
                                      String doctorName, LocalDateTime applicationTime, int urgency, boolean invalid,
                                      Long lisComboId, String lisComboName, Map<String, Object> lisCombo,
                                      BigDecimal amount, String sourceStatus) {
        jdbcTemplate.update(
                "INSERT INTO bgxt_inpatient_application (application_no, patient_id, visit_no, patient_name, bed_no, " +
                        "gender, age, age_unit, specimen_type_code, specimen_type, container_type, test_items, " +
                        "dept_code, dept_name, doctor_code, doctor_name, application_time, urgency, external_flag, " +
                        "invalid_flag, sample_status, his_synced_at, remark, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', ?, ?, ?, ?, ?, ?, 0, ?, 0, NOW(), ?, NOW(), NOW()) " +
                        "ON DUPLICATE KEY UPDATE patient_id = COALESCE(VALUES(patient_id), patient_id), " +
                        "visit_no = COALESCE(VALUES(visit_no), visit_no), patient_name = VALUES(patient_name), " +
                        "bed_no = COALESCE(VALUES(bed_no), bed_no), gender = VALUES(gender), age = VALUES(age), " +
                        "age_unit = VALUES(age_unit), specimen_type_code = COALESCE(VALUES(specimen_type_code), specimen_type_code), " +
                        "specimen_type = COALESCE(VALUES(specimen_type), specimen_type), " +
                        "container_type = COALESCE(VALUES(container_type), container_type), dept_code = COALESCE(VALUES(dept_code), dept_code), " +
                        "dept_name = COALESCE(VALUES(dept_name), dept_name), doctor_code = COALESCE(VALUES(doctor_code), doctor_code), " +
                        "doctor_name = COALESCE(VALUES(doctor_name), doctor_name), " +
                        "application_time = COALESCE(VALUES(application_time), application_time), urgency = VALUES(urgency), " +
                        "invalid_flag = VALUES(invalid_flag), his_synced_at = NOW(), remark = VALUES(remark), updated_at = NOW()",
                orderNo, patientId, visitNo, patientName, bedNo, gender, age, ageUnit, specimenTypeCode,
                specimenType, containerType, deptCode, deptName, doctorCode, doctorName, timestamp(applicationTime),
                urgency, invalid ? 1 : 0, "HIS组合项目单同步：" + defaultText(sourceStatus, "有效")
        );
        String testItems = jdbcTemplate.queryForObject(
                "SELECT GROUP_CONCAT(DISTINCT lis_combo_name ORDER BY id SEPARATOR '、') FROM lis_interface_order_combo " +
                        "WHERE source_id = ? AND his_order_no = ? AND lis_combo_id IS NOT NULL",
                String.class, sourceId, orderNo);
        if (StringUtils.hasText(testItems)) {
            jdbcTemplate.update("UPDATE bgxt_inpatient_application SET test_items = ?, updated_at = NOW() WHERE application_no = ?",
                    testItems, orderNo);
        }
        syncLinkedInpatientSample(orderNo);

        // 住院采样与门诊共用申请项目分管逻辑，HIS 组合明细必须同步到患者申请项目表。
        jdbcTemplate.update(
                "INSERT INTO bgxt_patient_application (application_no, visit_type, patient_name, gender, age, " +
                        "inpatient_no, application_time, status, created_at, updated_at) " +
                        "VALUES (?, '住院', ?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                        "ON DUPLICATE KEY UPDATE patient_name = VALUES(patient_name), gender = VALUES(gender), " +
                        "age = VALUES(age), inpatient_no = COALESCE(VALUES(inpatient_no), inpatient_no), " +
                        "application_time = COALESCE(VALUES(application_time), application_time), " +
                        "status = VALUES(status), updated_at = NOW()",
                orderNo, patientName, gender, age,
                defaultText(patientId, visitNo), timestamp(applicationTime), invalid ? 0 : 1
        );
        Long applicationId = jdbcTemplate.queryForObject(
                "SELECT id FROM bgxt_patient_application WHERE application_no = ? LIMIT 1",
                Long.class, orderNo
        );
        if (applicationId == null || lisComboId == null) return;

        String statusCode = invalid ? "已作废" : "待采样";
        int printBarcode = invalid ? 1 : 0;
        String itemName = defaultText(text(lisCombo.get("lisComboName")), lisComboName);
        List<Long> itemIds;
        if (StringUtils.hasText(orderItemNo)) {
            itemIds = jdbcTemplate.queryForList(
                    "SELECT id FROM bgxt_patient_application_item WHERE application_id = ? AND his_order_item_no = ? ORDER BY id LIMIT 1",
                    Long.class, applicationId, orderItemNo);
        } else {
            itemIds = jdbcTemplate.queryForList(
                    "SELECT id FROM bgxt_patient_application_item WHERE application_id = ? AND combo_id = ? ORDER BY id LIMIT 1",
                    Long.class, applicationId, lisComboId.intValue());
        }
        if (itemIds.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO bgxt_patient_application_item (application_id, his_order_item_no, combo_id, project_name, specimen_type, " +
                            "urgent, project_code, status_code, category, amount, print_barcode, created_at) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())",
                    applicationId, orderItemNo, lisComboId.intValue(), itemName, specimenType, urgency,
                    pick(lisCombo, "hisComboCode"), statusCode, pick(lisCombo, "category"), amount, printBarcode
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE bgxt_patient_application_item SET his_order_item_no = COALESCE(?, his_order_item_no), " +
                            "project_name = ?, specimen_type = ?, urgent = ?, project_code = ?, " +
                            "status_code = CASE WHEN COALESCE(print_barcode, 0) = 1 THEN status_code ELSE ? END, " +
                            "category = ?, amount = ?, " +
                            "print_barcode = CASE WHEN COALESCE(print_barcode, 0) = 1 THEN 1 ELSE ? END WHERE id = ?",
                    orderItemNo, itemName, specimenType, urgency, pick(lisCombo, "hisComboCode"),
                    statusCode, pick(lisCombo, "category"), amount, printBarcode, itemIds.get(0)
            );
        }
    }

    private void syncLinkedInpatientSample(String orderNo) {
        jdbcTemplate.update(
                "UPDATE bgxt_brxx b " +
                        "JOIN bgxt_inpatient_application a ON a.application_no = ? " +
                        "SET b.ksdm = COALESCE(NULLIF(a.dept_code, ''), b.ksdm), " +
                        "b.brch = COALESCE(NULLIF(a.bed_no, ''), b.brch), " +
                        "b.sjys = COALESCE(NULLIF(a.doctor_name, ''), NULLIF(a.doctor_code, ''), b.sjys), " +
                        "b.bgbh = COALESCE(NULLIF(b.bgbh, ''), a.application_no), " +
                        "b.brbh = COALESCE(NULLIF(b.brbh, ''), NULLIF(a.patient_id, ''), " +
                        "NULLIF(a.id_card, ''), NULLIF(a.visit_no, '')), " +
                        "b.brxm = COALESCE(NULLIF(b.brxm, ''), NULLIF(a.patient_name, '')), " +
                        "b.brnl = COALESCE(NULLIF(b.brnl, ''), NULLIF(a.age, '')), " +
                        "b.lczd = COALESCE(NULLIF(a.special_disease, ''), b.lczd), " +
                        "b.zjhm = COALESCE(NULLIF(a.id_card, ''), b.zjhm), " +
                        "b.jyrq = COALESCE(b.jyrq, a.application_time), " +
                        "b.syqk = CASE WHEN a.urgency IS NULL THEN b.syqk ELSE a.urgency END, " +
                        "b.bz = COALESCE(NULLIF(a.remark, ''), b.bz) " +
                        "WHERE a.sample_id = b.brxx_id " +
                        "OR (b.bgbh IS NOT NULL AND b.bgbh <> '' AND " +
                        "b.bgbh COLLATE utf8mb4_unicode_ci = a.application_no COLLATE utf8mb4_unicode_ci) " +
                        "OR (b.brxx_tmh IS NOT NULL AND b.brxx_tmh <> '' AND " +
                        "b.brxx_tmh COLLATE utf8mb4_unicode_ci = a.barcode_no COLLATE utf8mb4_unicode_ci)",
                orderNo
        );
    }

    private Map<String, Object> requireLisComboByHisCode(String hisComboCode) {
        Map<String, Object> combo = findLisComboByHisCode(hisComboCode);
        if (combo == null) {
            throw new IllegalArgumentException("HIS组合编码 " + hisComboCode + " 未匹配到 LIS 组合项目，请先在组合项目中维护 HIS 编码");
        }
        return combo;
    }

    private Map<String, Object> findLisComboByHisCode(String hisComboCode) {
        if (!StringUtils.hasText(hisComboCode)) return null;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT z.zhid AS lisComboId, z.zhmc AS lisComboName, z.his_xmdm AS hisComboCode, " +
                        "z.bbzl AS specimenTypeCode, z.sfbz AS amount, z.zhlx AS category, z.zh_cjyq AS containerType, " +
                        "d.bmsm AS specimenTypeName FROM bgxt_xmzh_zb z " +
                        "LEFT JOIN sys_bbzl_dict d ON d.bm = z.bbzl " +
                        "WHERE z.his_xmdm = ? AND COALESCE(z.qybz, 1) = 1 ORDER BY z.zhid LIMIT 1",
                hisComboCode.trim()
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private String orderComboKey(String orderNo, String orderItemNo, String comboCode) {
        String itemKey = StringUtils.hasText(orderItemNo) ? orderItemNo.trim() : comboCode.trim();
        String value = orderNo.trim() + "|" + itemKey;
        return value.length() <= 255 ? value : value.substring(0, 255);
    }

    private String normalizeVisitType(String value) {
        String visitType = text(value);
        if (visitType.contains("住") || visitType.toUpperCase(Locale.ROOT).contains("INPATIENT")) return "住院";
        return "门诊";
    }

    private int normalizeUrgency(Object value) {
        BigDecimal number = pickDecimal(Collections.singletonMap("value", value), "value");
        if (number != null && number.compareTo(BigDecimal.ZERO) > 0) return 1;
        String text = text(value).toUpperCase(Locale.ROOT);
        return text.contains("急") || "YES".equals(text) || "TRUE".equals(text) ? 1 : 0;
    }

    private boolean isInvalidStatus(String status) {
        String value = text(status).toUpperCase(Locale.ROOT);
        return "0".equals(value) || "INVALID".equals(value) || "CANCEL".equals(value)
                || "CANCELED".equals(value) || "CANCELLED".equals(value)
                || value.contains("作废") || value.contains("取消");
    }

    private void insertSyncLog(Long taskLogId, Long taskId, Long sourceId, String syncType, String dataKey,
                               String operation, String status, String message, Map<String, Object> row) {
        jdbcTemplate.update(
                "INSERT INTO lis_interface_sync_log (task_log_id, task_id, source_id, sync_type, data_key, operation_type, " +
                        "status, message, data_json) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                taskLogId, taskId, sourceId, syncType, dataKey, operation, status, abbreviate(message, 1000), json(row)
        );
    }

    private String candidateCodeColumn(String syncType) {
        return switch (syncType) {
            case "COMBO" -> "his_combo_code";
            case "ITEM" -> "his_item_code";
            case "USER" -> "his_user_code";
            case "DEPT" -> "his_dept_code";
            case "PATIENT" -> "his_patient_id";
            case "ORDER_COMBO" -> "his_order_no";
            default -> throw new IllegalArgumentException("不支持的同步类型");
        };
    }

    private String candidateNameColumn(String syncType) {
        return switch (syncType) {
            case "COMBO" -> "his_combo_name";
            case "ITEM" -> "his_item_name";
            case "USER" -> "his_user_name";
            case "DEPT" -> "his_dept_name";
            case "PATIENT" -> "patient_name";
            case "ORDER_COMBO" -> "patient_name";
            default -> throw new IllegalArgumentException("不支持的同步类型");
        };
    }

    private String mirrorTable(String syncType) {
        return switch (syncType) {
            case "COMBO" -> "lis_interface_combo";
            case "ITEM" -> "lis_interface_item";
            case "USER" -> "lis_interface_user";
            case "DEPT" -> "lis_interface_dept";
            case "PATIENT" -> "lis_interface_patient";
            case "ORDER_COMBO" -> "lis_interface_order_combo";
            default -> throw new IllegalArgumentException("不支持的同步类型");
        };
    }

    private String mirrorCodeColumn(String syncType) {
        return switch (syncType) {
            case "COMBO" -> "his_combo_code";
            case "ITEM" -> "his_item_code";
            case "USER" -> "his_user_code";
            case "DEPT" -> "his_dept_code";
            case "PATIENT" -> "his_patient_id";
            case "ORDER_COMBO" -> "order_key";
            default -> throw new IllegalArgumentException("不支持的同步类型");
        };
    }

    private Map<String, Object> findMirrorRecord(String syncType, Long sourceId, String dataKey) {
        if (!StringUtils.hasText(dataKey)) return null;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM " + mirrorTable(syncType) + " WHERE source_id = ? AND " +
                        mirrorCodeColumn(syncType) + " = ? LIMIT 1",
                sourceId,
                dataKey
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> toCandidateRow(String syncType, Map<String, Object> row,
                                                Map<String, Object> mirrorRow) {
        Map<String, Object> item = new LinkedHashMap<>();
        String key = dataKey(syncType, row);
        item.put("candidateKey", key);
        item.put("dataKey", key);
        boolean synced = mirrorRow != null;
        item.put("synced", synced);
        item.put("changed", synced && candidateChanged(syncType, row, mirrorRow));
        if (synced) {
            item.put("id", mirrorRow.get("id"));
            item.put("syncTime", formatDateTime(dateTimeValue(mirrorRow.get("sync_time"))));
        }
        switch (syncType) {
            case "COMBO" -> {
                item.put("hisComboCode", pick(row, "his_combo_code", "combo_code", "zbdm"));
                item.put("hisComboName", pick(row, "his_combo_name", "combo_name", "zbmc"));
                item.put("amount", pickDecimal(row, "amount", "je", "price"));
            }
            case "ITEM" -> {
                item.put("hisItemCode", pick(row, "his_item_code", "item_code", "xmdm"));
                item.put("hisItemName", pick(row, "his_item_name", "item_name", "xmmc"));
                item.put("hisComboCode", pick(row, "his_combo_code", "combo_code", "zbdm"));
                item.put("unit", pick(row, "unit", "xmdw"));
            }
            case "USER" -> {
                item.put("hisUserCode", pick(row, "his_user_code", "user_code", "czydm"));
                item.put("userAccount", pick(row, "user_account", "userAccount"));
                item.put("hisUserName", pick(row, "his_user_name", "user_name", "czyxm"));
                item.put("hisDeptCode", pick(row, "his_dept_code", "dept_code", "ksdm"));
                item.put("hisDeptName", pick(row, "his_dept_name", "dept_name", "ksmc"));
                item.put("pinyinCode", pick(row, "pinyin_code", "pinyinCode", "pym"));
                item.put("titleCode", pick(row, "title_code", "titleCode", "zcdm"));
                item.put("workgroupCode", pick(row, "workgroup_code", "workgroupCode", "gzzdm"));
                item.put("idCardNo", pick(row, "id_card_no", "idCardNo", "czysfzhm"));
                item.put("doctorFlag", defaultInt(pick(row, "doctor_flag", "doctorFlag", "ysbz"), 0));
                item.put("operatorFlag", defaultInt(pick(row, "operator_flag", "operatorFlag", "czybz"), 0));
                item.put("enabled", defaultInt(pick(row, "enabled"), 1));
            }
            case "DEPT" -> {
                item.put("hisDeptCode", pick(row, "his_dept_code", "dept_code", "ksdm"));
                item.put("hisDeptName", pick(row, "his_dept_name", "dept_name", "ksmc"));
                item.put("pinyinCode", pick(row, "pinyin_code", "pinyinCode", "pym"));
                item.put("deptTypeCode", pick(row, "dept_type_code", "deptTypeCode", "ksxz"));
                item.put("deptTypeName", pick(row, "dept_type_name", "deptTypeName"));
                item.put("centerFlag", defaultInt(pick(row, "center_flag", "centerFlag", "zxbz"), 0));
                item.put("enabled", defaultInt(pick(row, "enabled"), 1));
            }
            case "PATIENT" -> {
                item.put("hisPatientId", pick(row, "his_patient_id", "patient_id", "brbh", "yzh"));
                item.put("patientName", pick(row, "patient_name", "brxm", "name"));
                item.put("patientSex", pick(row, "patient_sex", "brxb", "sex"));
                item.put("patientAge", pick(row, "patient_age", "brnl", "age"));
            }
            case "ORDER_COMBO" -> {
                item.put("hisOrderNo", pick(row, "his_order_no", "order_no", "application_no", "sqdh"));
                item.put("hisOrderItemNo", pick(row, "his_order_item_no", "order_item_no", "item_no"));
                item.put("hisComboCode", pick(row, "his_combo_code", "combo_code", "zbdm"));
                item.put("hisComboName", pick(row, "his_combo_name", "combo_name", "zbmc"));
                item.put("patientId", pick(row, "patient_id", "outpatient_no", "inpatient_no", "brbh", "yzh"));
                item.put("patientName", pick(row, "patient_name", "brxm", "name"));
                item.put("gender", pick(row, "gender", "patient_sex", "brxb", "sex"));
                item.put("age", pick(row, "age", "patient_age", "brnl"));
                item.put("ageUnit", pick(row, "age_unit", "ageUnit", "nllx"));
                item.put("visitType", defaultText(pick(row, "visit_type", "visitType", "brlb"), "门诊"));
                item.put("visitNo", pick(row, "visit_no", "visitNo", "jzhm"));
                item.put("outpatientNo", pick(row, "outpatient_no", "outpatientNo", "mzh"));
                item.put("inpatientNo", pick(row, "inpatient_no", "inpatientNo", "zyh"));
                item.put("bedNo", pick(row, "bed_no", "bedNo", "brch"));
                item.put("deptCode", pick(row, "dept_code", "deptCode", "ksdm"));
                item.put("deptName", pick(row, "dept_name", "deptName", "ksmc"));
                item.put("doctorCode", pick(row, "doctor_code", "doctorCode", "sjys"));
                item.put("doctorName", pick(row, "doctor_name", "doctorName"));
                item.put("specimenTypeCode", pick(row, "specimen_type_code", "specimenTypeCode", "bbzl"));
                item.put("specimenType", pick(row, "specimen_type", "specimenType", "bmsm"));
                item.put("containerType", pick(row, "container_type", "containerType", "cjyq"));
                item.put("urgency", pickDecimal(row, "urgency", "urgent", "syqk"));
                item.put("amount", pickDecimal(row, "amount", "je", "price", "sfbz"));
                item.put("chargeStatus", normalizeChargeStatus(pickObject(row, "charge_status", "chargeStatus", "sfzt", "charge_flag")));
                item.put("applicationTime", formatDateTime(pickDateTime(row, "application_time", "applicationTime", "jyrq")));
                Map<String, Object> lisCombo = findLisComboByHisCode(pick(row, "his_combo_code", "combo_code", "zbdm"));
                item.put("lisComboId", lisCombo == null ? null : lisCombo.get("lisComboId"));
                item.put("lisComboName", lisCombo == null ? "" : lisCombo.get("lisComboName"));
                item.put("mappingStatus", lisCombo == null ? "UNMATCHED" : "MATCHED");
                item.put("mappingMessage", lisCombo == null ? "未匹配到 LIS 组合项目" : "已匹配");
            }
            default -> throw new IllegalArgumentException("不支持的同步类型");
        }
        item.put("sourceUpdateTime", formatDateTime(pickDateTime(row, "update_time")));
        return item;
    }

    private boolean candidateChanged(String syncType, Map<String, Object> row, Map<String, Object> mirrorRow) {
        return switch (syncType) {
            case "COMBO" -> !text(pick(row, "his_combo_name", "combo_name", "zbmc"))
                    .equals(text(pick(mirrorRow, "his_combo_name", "hisComboName")))
                    || decimalChanged(row, mirrorRow, "amount", "je", "price");
            case "ITEM" -> !text(pick(row, "his_item_name", "item_name", "xmmc"))
                    .equals(text(pick(mirrorRow, "his_item_name", "hisItemName")))
                    || !text(pick(row, "his_combo_code", "combo_code", "zbdm"))
                    .equals(text(pick(mirrorRow, "his_combo_code", "hisComboCode")))
                    || !text(pick(row, "unit", "xmdw"))
                    .equals(text(pick(mirrorRow, "unit")));
            case "USER" -> !text(pick(row, "user_account", "userAccount"))
                    .equals(text(pick(mirrorRow, "user_account", "userAccount")))
                    || !text(pick(row, "his_user_name", "user_name", "czyxm"))
                    .equals(text(pick(mirrorRow, "his_user_name", "hisUserName")))
                    || !text(pick(row, "his_dept_code", "dept_code", "ksdm"))
                    .equals(text(pick(mirrorRow, "his_dept_code", "hisDeptCode")))
                    || !text(pick(row, "his_dept_name", "dept_name", "ksmc"))
                    .equals(text(pick(mirrorRow, "his_dept_name", "hisDeptName")))
                    || !text(pick(row, "pinyin_code", "pinyinCode", "pym"))
                    .equals(text(pick(mirrorRow, "pinyin_code", "pinyinCode")))
                    || !text(pick(row, "title_code", "titleCode", "zcdm"))
                    .equals(text(pick(mirrorRow, "title_code", "titleCode")))
                    || !text(pick(row, "workgroup_code", "workgroupCode", "gzzdm"))
                    .equals(text(pick(mirrorRow, "workgroup_code", "workgroupCode")))
                    || !text(pick(row, "id_card_no", "idCardNo", "czysfzhm"))
                    .equals(text(pick(mirrorRow, "id_card_no", "idCardNo")))
                    || intChanged(pick(row, "doctor_flag", "doctorFlag", "ysbz"),
                    pick(mirrorRow, "doctor_flag", "doctorFlag"), 0)
                    || intChanged(pick(row, "operator_flag", "operatorFlag", "czybz"),
                    pick(mirrorRow, "operator_flag", "operatorFlag"), 0)
                    || intChanged(pick(row, "enabled"), pick(mirrorRow, "enabled"), 1);
            case "DEPT" -> !text(pick(row, "his_dept_name", "dept_name", "ksmc"))
                    .equals(text(pick(mirrorRow, "his_dept_name", "hisDeptName")))
                    || !text(pick(row, "pinyin_code", "pinyinCode", "pym"))
                    .equals(text(pick(mirrorRow, "pinyin_code", "pinyinCode")))
                    || !text(pick(row, "dept_type_code", "deptTypeCode", "ksxz"))
                    .equals(text(pick(mirrorRow, "dept_type_code", "deptTypeCode")))
                    || !text(pick(row, "dept_type_name", "deptTypeName"))
                    .equals(text(pick(mirrorRow, "dept_type_name", "deptTypeName")))
                    || intChanged(pick(row, "center_flag", "centerFlag", "zxbz"),
                    pick(mirrorRow, "center_flag", "centerFlag"), 0)
                    || intChanged(pick(row, "enabled"), pick(mirrorRow, "enabled"), 1);
            case "PATIENT" -> !text(pick(row, "patient_name", "brxm", "name"))
                    .equals(text(pick(mirrorRow, "patient_name", "patientName")))
                    || !text(pick(row, "patient_sex", "brxb", "sex"))
                    .equals(text(pick(mirrorRow, "patient_sex", "patientSex")))
                    || !text(pick(row, "patient_age", "brnl", "age"))
                    .equals(text(pick(mirrorRow, "patient_age", "patientAge")));
            case "ORDER_COMBO" -> orderComboChanged(row, mirrorRow);
            default -> false;
        };
    }

    private boolean orderComboChanged(Map<String, Object> source, Map<String, Object> mirror) {
        return !text(pick(source, "his_order_item_no", "hisOrderItemNo", "order_item_no", "item_no"))
                .equals(text(pick(mirror, "his_order_item_no", "hisOrderItemNo")))
                || !text(pick(source, "his_combo_code", "combo_code", "zbdm"))
                .equals(text(pick(mirror, "his_combo_code", "hisComboCode")))
                || !text(pick(source, "his_combo_name", "combo_name", "zbmc"))
                .equals(text(pick(mirror, "his_combo_name", "hisComboName")))
                || !text(pick(source, "patient_id", "outpatient_no", "inpatient_no", "brbh", "yzh"))
                .equals(text(pick(mirror, "patient_id", "patientId")))
                || !text(pick(source, "patient_name", "brxm", "name"))
                .equals(text(pick(mirror, "patient_name", "patientName")))
                || !text(pick(source, "gender", "patient_sex", "brxb", "sex"))
                .equals(text(pick(mirror, "gender", "patient_sex")))
                || !text(pick(source, "age", "patient_age", "brnl"))
                .equals(text(pick(mirror, "age", "patient_age")))
                || !text(pick(source, "age_unit", "ageUnit", "nllx"))
                .equals(text(pick(mirror, "age_unit", "ageUnit")))
                || !normalizeVisitType(pick(source, "visit_type", "visitType", "brlb"))
                .equals(normalizeVisitType(pick(mirror, "visit_type", "visitType")))
                || !text(pick(source, "visit_no", "visitNo", "jzhm"))
                .equals(text(pick(mirror, "visit_no", "visitNo")))
                || !text(pick(source, "outpatient_no", "outpatientNo", "mzh"))
                .equals(text(pick(mirror, "outpatient_no", "outpatientNo")))
                || !text(pick(source, "inpatient_no", "inpatientNo", "zyh"))
                .equals(text(pick(mirror, "inpatient_no", "inpatientNo")))
                || !text(pick(source, "bed_no", "bedNo", "brch"))
                .equals(text(pick(mirror, "bed_no", "bedNo")))
                || !text(pick(source, "dept_code", "deptCode", "ksdm"))
                .equals(text(pick(mirror, "dept_code", "deptCode")))
                || !text(pick(source, "dept_name", "deptName", "ksmc"))
                .equals(text(pick(mirror, "dept_name", "deptName")))
                || !text(pick(source, "doctor_code", "doctorCode", "sjys"))
                .equals(text(pick(mirror, "doctor_code", "doctorCode")))
                || !text(pick(source, "doctor_name", "doctorName"))
                .equals(text(pick(mirror, "doctor_name", "doctorName")))
                || !text(pick(source, "specimen_type_code", "specimenTypeCode", "bbzl"))
                .equals(text(pick(mirror, "specimen_type_code", "specimenTypeCode")))
                || !text(pick(source, "specimen_type", "specimenType", "bmsm"))
                .equals(text(pick(mirror, "specimen_type", "specimenType")))
                || !text(pick(source, "container_type", "containerType", "cjyq"))
                .equals(text(pick(mirror, "container_type", "containerType")))
                || !normalizeChargeStatus(pickObject(source, "charge_status", "chargeStatus", "sfzt", "charge_flag"))
                .equals(normalizeChargeStatus(pickObject(mirror, "charge_status", "chargeStatus")))
                || intChanged(pick(source, "urgency", "urgent", "syqk"), pick(mirror, "urgency", "urgent"), 0)
                || decimalChanged(source, mirror, "amount", "je", "price", "sfbz")
                || dateTimeChanged(
                        pick(source, "application_time", "applicationTime", "jyrq"),
                        pick(mirror, "application_time", "applicationTime")
                )
                || !text(pick(source, "status", "sourceStatus", "source_status"))
                .equals(text(pick(mirror, "source_status", "sourceStatus")));
    }

    private boolean dateTimeChanged(Object sourceValue, Object mirrorValue) {
        LocalDateTime source = dateTimeValue(sourceValue);
        LocalDateTime mirror = dateTimeValue(mirrorValue);
        if (source == null && mirror == null) return false;
        if (source == null || mirror == null) return true;
        return !source.withNano(0).equals(mirror.withNano(0));
    }

    private boolean decimalChanged(Map<String, Object> source, Map<String, Object> mirror, String... aliases) {
        BigDecimal sourceValue = pickDecimal(source, aliases);
        BigDecimal mirrorValue = pickDecimal(mirror, "amount", "je", "price");
        if (sourceValue == null && mirrorValue == null) return false;
        if (sourceValue == null || mirrorValue == null) return true;
        return sourceValue.compareTo(mirrorValue) != 0;
    }

    private boolean intChanged(Object source, Object mirror, int defaultValue) {
        return flagValue(source, defaultValue) != flagValue(mirror, defaultValue);
    }

    private int flagValue(Object value, int defaultValue) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return defaultValue;
        return boolValue(value);
    }

    private Long saveComboMirror(Long id, Long sourceId, Map<String, Object> data) {
        String code = pick(data, "hisComboCode", "his_combo_code", "comboCode");
        String name = pick(data, "hisComboName", "his_combo_name", "comboName");
        BigDecimal amount = pickDecimal(data, "amount", "je", "price");
        if (amount == null) amount = BigDecimal.ZERO;
        if (!StringUtils.hasText(code)) throw new IllegalArgumentException("HIS组合编码不能为空");
        if (!StringUtils.hasText(name)) throw new IllegalArgumentException("HIS组合名称不能为空");
        ensureMirrorUnique("lis_interface_combo", "his_combo_code", sourceId, code, id);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_combo (source_id, his_combo_code, his_combo_name, amount, " +
                            "source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, NOW(), NOW(), ?)",
                    sourceId, code, name, amount, json(Collections.singletonMap("manual", true))
            );
            return lastInsertId();
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_combo SET source_id = ?, his_combo_code = ?, his_combo_name = ?, amount = ?, " +
                        "source_update_time = NOW(), sync_time = NOW() WHERE id = ?",
                sourceId, code, name, amount, id
        );
        return id;
    }

    private Long saveItemMirror(Long id, Long sourceId, Map<String, Object> data) {
        String code = pick(data, "hisItemCode", "his_item_code", "itemCode");
        String name = pick(data, "hisItemName", "his_item_name", "itemName");
        String comboCode = pick(data, "hisComboCode", "his_combo_code", "comboCode");
        String unit = pick(data, "unit", "hisUnit");
        if (!StringUtils.hasText(code)) throw new IllegalArgumentException("HIS细项编码不能为空");
        if (!StringUtils.hasText(name)) throw new IllegalArgumentException("HIS细项名称不能为空");
        ensureMirrorUnique("lis_interface_item", "his_item_code", sourceId, code, id);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_item (source_id, his_item_code, his_item_name, his_combo_code, unit, " +
                            "source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, NOW(), NOW(), ?)",
                    sourceId, code, name, comboCode, unit, json(Collections.singletonMap("manual", true))
            );
            return lastInsertId();
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_item SET source_id = ?, his_item_code = ?, his_item_name = ?, " +
                        "his_combo_code = ?, unit = ?, source_update_time = NOW(), sync_time = NOW() WHERE id = ?",
                sourceId, code, name, comboCode, unit, id
        );
        return id;
    }

    private Long saveUserMirror(Long id, Long sourceId, Map<String, Object> data) {
        String code = pick(data, "hisUserCode", "his_user_code", "userCode");
        String userAccount = pick(data, "userAccount", "user_account");
        String name = pick(data, "hisUserName", "his_user_name", "userName");
        String deptCode = pick(data, "hisDeptCode", "his_dept_code", "deptCode");
        String deptName = pick(data, "hisDeptName", "his_dept_name", "deptName");
        String pinyinCode = pick(data, "pinyinCode", "pinyin_code");
        String titleCode = pick(data, "titleCode", "title_code");
        String workgroupCode = pick(data, "workgroupCode", "workgroup_code");
        String idCardNo = pick(data, "idCardNo", "id_card_no");
        int doctorFlag = defaultInt(data.get("doctorFlag"), 0);
        int operatorFlag = defaultInt(data.get("operatorFlag"), 0);
        int enabled = defaultInt(data.get("enabled"), 1);
        if (!StringUtils.hasText(code)) throw new IllegalArgumentException("HIS用户编码不能为空");
        if (!StringUtils.hasText(name)) throw new IllegalArgumentException("HIS用户姓名不能为空");
        ensureMirrorUnique("lis_interface_user", "his_user_code", sourceId, code, id);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_user (source_id, his_user_code, user_account, his_user_name, his_dept_code, " +
                            "his_dept_name, pinyin_code, title_code, workgroup_code, id_card_no, doctor_flag, operator_flag, " +
                            "enabled, source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW(), ?)",
                    sourceId, code, userAccount, name, deptCode, deptName, pinyinCode, titleCode, workgroupCode,
                    idCardNo, doctorFlag, operatorFlag, enabled, json(Collections.singletonMap("manual", true))
            );
            return lastInsertId();
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_user SET source_id = ?, his_user_code = ?, user_account = ?, his_user_name = ?, " +
                        "his_dept_code = ?, his_dept_name = ?, pinyin_code = ?, title_code = ?, workgroup_code = ?, " +
                        "id_card_no = ?, doctor_flag = ?, operator_flag = ?, enabled = ?, source_update_time = NOW(), " +
                        "sync_time = NOW() WHERE id = ?",
                sourceId, code, userAccount, name, deptCode, deptName, pinyinCode, titleCode, workgroupCode,
                idCardNo, doctorFlag, operatorFlag, enabled, id
        );
        return id;
    }

    private Long saveDeptMirror(Long id, Long sourceId, Map<String, Object> data) {
        String code = pick(data, "hisDeptCode", "his_dept_code", "deptCode");
        String name = pick(data, "hisDeptName", "his_dept_name", "deptName");
        String pinyinCode = pick(data, "pinyinCode", "pinyin_code");
        String deptTypeCode = pick(data, "deptTypeCode", "dept_type_code");
        String deptTypeName = pick(data, "deptTypeName", "dept_type_name");
        int centerFlag = defaultInt(data.get("centerFlag"), 0);
        int enabled = defaultInt(data.get("enabled"), 1);
        if (!StringUtils.hasText(code)) throw new IllegalArgumentException("HIS科室编码不能为空");
        if (!StringUtils.hasText(name)) throw new IllegalArgumentException("HIS科室名称不能为空");
        ensureMirrorUnique("lis_interface_dept", "his_dept_code", sourceId, code, id);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_dept (source_id, his_dept_code, his_dept_name, pinyin_code, dept_type_code, " +
                            "dept_type_name, center_flag, enabled, source_update_time, sync_time, extra_json) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW(), ?)",
                    sourceId, code, name, pinyinCode, deptTypeCode, deptTypeName, centerFlag, enabled,
                    json(Collections.singletonMap("manual", true))
            );
            return lastInsertId();
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_dept SET source_id = ?, his_dept_code = ?, his_dept_name = ?, pinyin_code = ?, " +
                        "dept_type_code = ?, dept_type_name = ?, center_flag = ?, enabled = ?, source_update_time = NOW(), " +
                        "sync_time = NOW() WHERE id = ?",
                sourceId, code, name, pinyinCode, deptTypeCode, deptTypeName, centerFlag, enabled, id
        );
        return id;
    }

    private Long savePatientMirror(Long id, Long sourceId, Map<String, Object> data) {
        String patientId = pick(data, "hisPatientId", "his_patient_id", "patientId");
        String name = pick(data, "patientName", "patient_name", "name");
        String sex = pick(data, "patientSex", "patient_sex", "sex");
        String age = pick(data, "patientAge", "patient_age", "age");
        if (!StringUtils.hasText(patientId)) throw new IllegalArgumentException("HIS患者ID不能为空");
        if (!StringUtils.hasText(name)) throw new IllegalArgumentException("患者姓名不能为空");
        ensureMirrorUnique("lis_interface_patient", "his_patient_id", sourceId, patientId, id);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO lis_interface_patient (source_id, his_patient_id, patient_name, patient_sex, " +
                            "patient_age, source_update_time, sync_time, extra_json) VALUES (?, ?, ?, ?, ?, NOW(), NOW(), ?)",
                    sourceId, patientId, name, sex, age, json(Collections.singletonMap("manual", true))
            );
            return lastInsertId();
        }
        jdbcTemplate.update(
                "UPDATE lis_interface_patient SET source_id = ?, his_patient_id = ?, patient_name = ?, " +
                        "patient_sex = ?, patient_age = ?, source_update_time = NOW(), sync_time = NOW() WHERE id = ?",
                sourceId, patientId, name, sex, age, id
        );
        return id;
    }

    private Long saveOrderComboMirror(Long id, Long sourceId, Map<String, Object> data) {
        String orderNo = pick(data, "hisOrderNo", "his_order_no", "orderNo", "applicationNo");
        String comboCode = pick(data, "hisComboCode", "his_combo_code", "comboCode");
        if (!StringUtils.hasText(orderNo)) throw new IllegalArgumentException("HIS申请单号不能为空");
        if (!StringUtils.hasText(comboCode)) throw new IllegalArgumentException("HIS组合编码不能为空");
        String orderKey = orderComboKey(orderNo, pick(data, "hisOrderItemNo", "his_order_item_no", "orderItemNo"), comboCode);
        if (id == null) {
            ensureMirrorUnique("lis_interface_order_combo", "order_key", sourceId, orderKey, null);
        } else {
            ensureMirrorUnique("lis_interface_order_combo", "order_key", sourceId, orderKey, id);
        }
        upsertOrderCombo(sourceId, data, id);
        if (id != null) return id;
        return jdbcTemplate.queryForObject(
                "SELECT id FROM lis_interface_order_combo WHERE source_id = ? AND order_key = ? LIMIT 1",
                Long.class, sourceId, orderKey);
    }

    private void ensureMirrorUnique(String table, String codeColumn, Long sourceId, String code, Long id) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ").append(table)
                .append(" WHERE source_id = ? AND ").append(codeColumn).append(" = ?");
        List<Object> args = new ArrayList<>(Arrays.asList(sourceId, code));
        if (id != null) {
            sql.append(" AND id <> ?");
            args.add(id);
        }
        if (count(sql.toString(), args.toArray()) > 0) {
            throw new IllegalArgumentException("该 HIS 编码已存在，不能重复保存");
        }
    }

    private Long lastInsertId() {
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private String resolveViewName(Map<String, Object> source, String syncType) {
        return switch (syncType) {
            case "COMBO" -> defaultText(source.get("comboViewName"), "V_HIS_COMBO_PROJECT");
            case "ITEM" -> defaultText(source.get("itemViewName"), "V_HIS_ITEM_PROJECT");
            case "USER" -> defaultText(source.get("userViewName"), "V_HIS_USER");
            case "DEPT" -> defaultText(source.get("deptViewName"), "V_HIS_DEPT");
            case "PATIENT" -> defaultText(source.get("patientViewName"), "V_HIS_PATIENT");
            case "ORDER_COMBO" -> defaultText(source.get("orderComboViewName"), "V_HIS_COMBO_ORDER");
            default -> throw new IllegalArgumentException("不支持的同步类型");
        };
    }

    private String dataKey(String syncType, Map<String, Object> row) {
        return switch (syncType) {
            case "COMBO" -> pick(row, "his_combo_code", "combo_code", "zbdm");
            case "ITEM" -> pick(row, "his_item_code", "item_code", "xmdm");
            case "USER" -> pick(row, "his_user_code", "user_code", "czydm");
            case "DEPT" -> pick(row, "his_dept_code", "dept_code", "ksdm");
            case "PATIENT" -> pick(row, "his_patient_id", "patient_id", "brbh", "yzh");
            case "ORDER_COMBO" -> {
                String orderNo = pick(row, "his_order_no", "order_no", "application_no", "sqdh");
                String comboCode = pick(row, "his_combo_code", "combo_code", "zbdm");
                if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(comboCode)) yield "";
                yield orderComboKey(orderNo, pick(row, "his_order_item_no", "order_item_no", "item_no"), comboCode);
            }
            default -> "";
        };
    }

    private Map<String, Object> requireDataSource(Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, source_name AS sourceName, db_type AS dbType, host, port, instance_name AS instanceName, " +
                        "database_name AS databaseName, username, password, timeout_seconds AS timeoutSeconds, " +
                        "combo_view_name AS comboViewName, item_view_name AS itemViewName, user_view_name AS userViewName, " +
                        "dept_view_name AS deptViewName, patient_view_name AS patientViewName, " +
                        "order_combo_view_name AS orderComboViewName, organize_id AS organizeId, " +
                        "order_status_callback_enabled AS orderStatusCallbackEnabled, " +
                        "outpatient_status_procedure AS outpatientStatusProcedure, " +
                        "inpatient_status_procedure AS inpatientStatusProcedure, enabled " +
                        "FROM lis_interface_datasource WHERE id = ? LIMIT 1",
                id
        );
        if (rows.isEmpty()) throw new IllegalArgumentException("数据源不存在");
        return rows.get(0);
    }

    private Map<String, Object> firstEnabledDataSource() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, source_name AS sourceName, db_type AS dbType, host, port, instance_name AS instanceName, " +
                        "database_name AS databaseName, username, password, timeout_seconds AS timeoutSeconds, " +
                        "combo_view_name AS comboViewName, item_view_name AS itemViewName, user_view_name AS userViewName, " +
                        "dept_view_name AS deptViewName, patient_view_name AS patientViewName, " +
                        "order_combo_view_name AS orderComboViewName, organize_id AS organizeId, " +
                        "order_status_callback_enabled AS orderStatusCallbackEnabled, " +
                        "outpatient_status_procedure AS outpatientStatusProcedure, " +
                        "inpatient_status_procedure AS inpatientStatusProcedure, enabled " +
                        "FROM lis_interface_datasource WHERE enabled = 1 ORDER BY id LIMIT 1"
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> requireTask(Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, task_name AS taskName, source_id AS sourceId, sync_type AS syncType, " +
                        "cron_expression AS cronExpression, enabled, timeout_seconds AS timeoutSeconds, " +
                        "start_time AS startTime, end_time AS endTime, last_sync_time AS lastSyncTime " +
                        "FROM lis_interface_task WHERE id = ? LIMIT 1",
                id
        );
        if (rows.isEmpty()) throw new IllegalArgumentException("任务不存在");
        return rows.get(0);
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private String safeIdentifier(String identifier) {
        String value = text(identifier);
        if (!value.matches("[A-Za-z0-9_$.]+")) {
            throw new IllegalArgumentException("视图名称不合法：" + value);
        }
        return value;
    }

    private String castString(String expression, String dbType) {
        return "MYSQL".equalsIgnoreCase(dbType)
                ? "CAST(" + expression + " AS CHAR)"
                : "CAST(" + expression + " AS VARCHAR(100))";
    }

    private String pick(Map<String, Object> row, String... aliases) {
        for (String alias : aliases) {
            Object value = row.get(alias);
            if (value == null) value = row.get(alias.toLowerCase(Locale.ROOT));
            if (value != null && StringUtils.hasText(String.valueOf(value))) {
                return String.valueOf(value).trim();
            }
        }
        return "";
    }

    private Object pickObject(Map<String, Object> row, String... aliases) {
        if (row == null) return null;
        for (String alias : aliases) {
            Object value = row.get(alias);
            if (value == null) value = row.get(alias.toLowerCase(Locale.ROOT));
            if (value != null && StringUtils.hasText(String.valueOf(value))) return value;
        }
        return null;
    }

    private boolean isChargePaid(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() == 1;
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) return false;
        String upper = text.toUpperCase(Locale.ROOT);
        if (Arrays.asList("1", "TRUE", "YES", "Y", "ON", "PAID", "CHARGED", "已收费", "已支付", "已结算")
                .contains(upper) || upper.contains("已收费") || upper.contains("已支付")) {
            return true;
        }
        try {
            return new BigDecimal(text).compareTo(BigDecimal.ONE) == 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private String normalizeChargeStatus(Object value) {
        if (isChargePaid(value)) return "1";
        String text = String.valueOf(value == null ? "" : value).trim().toUpperCase(Locale.ROOT);
        if ("2".equals(text) || "REFUND".equals(text) || "REFUNDED".equals(text)
                || text.contains("退费") || text.contains("退款")) {
            return "2";
        }
        return "0";
    }

    private String chargeStatusLabel(Object value) {
        String status = normalizeChargeStatus(value);
        if ("1".equals(status)) return "已收费";
        if ("2".equals(status)) return "已退费";
        return "未收费";
    }

    private BigDecimal pickDecimal(Map<String, Object> row, String... aliases) {
        for (String alias : aliases) {
            Object value = row.get(alias);
            if (value == null) value = row.get(alias.toLowerCase(Locale.ROOT));
            if (value == null) continue;
            if (value instanceof BigDecimal) return (BigDecimal) value;
            if (value instanceof Number) return new BigDecimal(value.toString());
            String text = String.valueOf(value).trim();
            if (!StringUtils.hasText(text)) continue;
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private LocalDateTime pickDateTime(Map<String, Object> row, String... aliases) {
        for (String alias : aliases) {
            Object value = row.get(alias);
            if (value == null) value = row.get(alias.toLowerCase(Locale.ROOT));
            LocalDateTime parsed = parseFlexibleDateTime(value);
            if (parsed != null) return parsed;
        }
        return null;
    }

    private Object normalizeJdbcValue(Object value) {
        if (value instanceof Timestamp) return ((Timestamp) value).toLocalDateTime();
        if (value instanceof java.sql.Date) return ((java.sql.Date) value).toLocalDate().atStartOfDay();
        if (value instanceof byte[]) return new String((byte[]) value);
        return value;
    }

    private List<Map<String, Object>> normalizeRows(List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            row.forEach((key, value) -> normalized.put(camelKey(key), normalizeJdbcValue(value)));
            result.add(normalized);
        }
        return result;
    }

    private String camelKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        boolean upperNext = false;
        for (char ch : lower.toCharArray()) {
            if (ch == '_') {
                upperNext = true;
            } else if (upperNext) {
                builder.append(Character.toUpperCase(ch));
                upperNext = false;
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private Timestamp timestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME_FORMATTER);
    }

    private void validateCron(String cron) {
        if (!StringUtils.hasText(cron)) throw new IllegalArgumentException("Cron 表达式不能为空");
        CronExpression.parse(cron);
    }

    private LocalDateTime initialNextRunTime(String cron, LocalDateTime startTime,
                                             LocalDateTime endTime, LocalDateTime base) {
        LocalDateTime effectiveBase = base;
        if (startTime != null && startTime.isAfter(effectiveBase)) {
            effectiveBase = startTime.minusSeconds(1);
        }
        LocalDateTime next = nextCronTime(cron, effectiveBase);
        if (next != null && endTime != null && next.isAfter(endTime)) return null;
        return next;
    }

    private LocalDateTime nextCronTime(String cron, LocalDateTime base) {
        return CronExpression.parse(cron).next(base);
    }

    private LocalDateTime parseDateTime(Object value) {
        String text = text(value);
        if (!StringUtils.hasText(text)) return null;
        try {
            return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
        } catch (Exception e) {
            throw new IllegalArgumentException("时间格式不正确，应为 yyyy-MM-dd HH:mm:ss");
        }
    }

    private LocalDateTime dateTimeValue(Object value) {
        return parseFlexibleDateTime(value);
    }

    private LocalDateTime parseFlexibleDateTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        if (value instanceof Timestamp) return ((Timestamp) value).toLocalDateTime();
        if (value instanceof java.sql.Date) return ((java.sql.Date) value).toLocalDate().atStartOfDay();
        if (value instanceof java.util.Date) {
            return LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), ZoneId.systemDefault());
        }
        if (value instanceof Number) {
            long epoch = ((Number) value).longValue();
            if (Math.abs(epoch) < 100000000000L) epoch = epoch * 1000L;
            return Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        String text = text(value);
        if (!StringUtils.hasText(text)) return null;
        try {
            return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception ignored) {
        }
        try {
            return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
        } catch (Exception ignored) {
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(text).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        } catch (Exception ignored) {
        }
        try {
            return Instant.parse(text).atZone(ZoneId.systemDefault()).toLocalDateTime();
        } catch (Exception ignored) {
        }
        return null;
    }

    private String normalizeSyncType(String syncType) {
        String value = text(syncType).toUpperCase(Locale.ROOT);
        if (!SUPPORTED_SYNC_TYPES.contains(value)) {
            throw new IllegalArgumentException("不支持的同步类型：" + syncType);
        }
        return value;
    }

    private int normalizePage(int page) {
        return Math.max(1, page);
    }

    private int normalizePageSize(int pageSize) {
        return Math.min(500, Math.max(1, pageSize));
    }

    private Map<String, Object> pageResult(List<Map<String, Object>> list, Long total, int page, int pageSize) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("list", list == null ? Collections.emptyList() : list);
        response.put("total", total == null ? 0L : total);
        response.put("page", page);
        response.put("pageSize", pageSize);
        return response;
    }

    private Map<String, Object> result(boolean success, String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", success);
        response.put("message", message);
        return response;
    }

    private Map<String, Object> result(boolean success, String message, String key, Object value) {
        Map<String, Object> response = result(success, message);
        response.put(key, value);
        return response;
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String defaultText(Object value, String defaultValue) {
        String text = text(value);
        return StringUtils.hasText(text) ? text : defaultValue;
    }

    private Long longValue(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return null;
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer intValue(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return null;
        if (value instanceof Boolean) return (Boolean) value ? 1 : 0;
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int defaultInt(Object value, int defaultValue) {
        Integer parsed = intValue(value);
        return parsed == null ? defaultValue : parsed;
    }

    private int boundedInt(Object value, int defaultValue, int min, int max) {
        int parsed = defaultInt(value, defaultValue);
        return Math.min(max, Math.max(min, parsed));
    }

    private int boolValue(Object value) {
        if (value == null) return 0;
        if (value instanceof Boolean) return (Boolean) value ? 1 : 0;
        if (value instanceof Number) return ((Number) value).intValue() == 0 ? 0 : 1;
        String text = String.valueOf(value).trim().toUpperCase(Locale.ROOT);
        return Arrays.asList("1", "TRUE", "YES", "Y", "ON", "是", "启用").contains(text) ? 1 : 0;
    }

    private String abbreviate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static class OrderComboSyncOutcome {
        private final SyncStats stats = new SyncStats();
        private LocalDateTime maxUpdateTime;
        private String message = "同步完成";
    }

    private static class OrderComboSyncConfig {
        private int incrementalEnabled = 1;
        private int orderBatchSize = 200;
        private int rowBatchSize = 2000;
        private int queryTimeoutSeconds = 30;
        private int lockTimeoutSeconds = 300;
        private int overlapSeconds = 60;
        private int catchupHours = 72;
        private int retryEnabled = 1;
        private String retryIntervals = "60,300,900,1800";
        private List<Integer> retryIntervalList = Arrays.asList(60, 300, 900, 1800);
        private int maxRetryCount = 10;
        private int stageRetentionHours = 24;
    }

    private static class OrderComboValidationIssue {
        private String errorCode;
        private String patientName;
        private String missingCodes;
        private String missingItems;
        private String message;
    }

    private static class OrderCounts {
        private int inserted;
        private int updated;
        private int skipped;
        private String lastOperation = "SKIP";
    }

    private static class SyncStats {
        private int total;
        private int inserted;
        private int updated;
        private int skipped;
        private int failed;
    }
}
