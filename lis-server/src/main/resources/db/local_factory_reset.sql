-- One-time local database reset for a clean LIS launch.
-- This file is intentionally NOT wired into spring.sql.init.data-locations.
-- Run it manually once, then run common_lis_seed.sql to rebuild the dictionary.

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS bgxt_sample_process (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    brxx_id INT NOT NULL,
    process_code TINYINT NOT NULL,
    process_name VARCHAR(30) NOT NULL,
    operator_code VARCHAR(64),
    operator_name VARCHAR(64),
    operate_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_bgxt_sample_process (brxx_id, process_code),
    INDEX idx_bgxt_sample_process_time (brxx_id, operate_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Historical patient, application, sample, result, printing and audit data.
TRUNCATE TABLE bgxt_sample_process;
TRUNCATE TABLE bgxt_brxx_log;
TRUNCATE TABLE bgxt_criticalvalue;
TRUNCATE TABLE bgxt_his_xm;
TRUNCATE TABLE bgxt_inpatient_application;
TRUNCATE TABLE bgxt_jgdyb;
TRUNCATE TABLE bgxt_jyjglog;
TRUNCATE TABLE bgxt_jyjg;
TRUNCATE TABLE bgxt_outpatient_sampling;
TRUNCATE TABLE bgxt_patient_application_item;
TRUNCATE TABLE bgxt_patient_application;
TRUNCATE TABLE bgxt_report_review_log;
TRUNCATE TABLE bgxt_sample_receive_record;
TRUNCATE TABLE bgxt_sample_reject_detail;
TRUNCATE TABLE bgxt_sample_reject;
TRUNCATE TABLE bgxt_brxx;
TRUNCATE TABLE his_inpatient_application_stage;
TRUNCATE TABLE sys_cjysz_mx;
TRUNCATE TABLE sys_cjysz_zb;
TRUNCATE TABLE sys_cj_image;
TRUNCATE TABLE sys_cjysz_settings;

-- Historical logs and quality-control records.
TRUNCATE TABLE sys_rz;
TRUNCATE TABLE sys_zkjl;
TRUNCATE TABLE qc_reagent;
TRUNCATE TABLE sys_zkpd;
TRUNCATE TABLE zk_nykpj;
TRUNCATE TABLE zk_nyskcl;
TRUNCATE TABLE zk_nyzkjg;
TRUNCATE TABLE zk_nyzkxm;

-- Legacy item, combination, instrument-relation and division-of-labor data.
TRUNCATE TABLE bgxt_yqxmzh;
TRUNCATE TABLE bgxt_xmzh_mx;
TRUNCATE TABLE bgxt_xmzh_zb;
TRUNCATE TABLE bgxt_xmzh_ygsjsz;
TRUNCATE TABLE bgxt_xmssyq;
TRUNCATE TABLE bgxt_ksyqsz;
TRUNCATE TABLE bgxt_tsbbsz;
TRUNCATE TABLE bgxt_tsxmtat;
TRUNCATE TABLE bgxt_xmmrz;
TRUNCATE TABLE sys_cjdzb;
TRUNCATE TABLE sys_xmckz;
TRUNCATE TABLE sys_jyxm_full;
TRUNCATE TABLE sys_bbzl;
TRUNCATE TABLE sys_bbzl_dict;
TRUNCATE TABLE bgxt_sgyssz;
TRUNCATE TABLE gzsz_zhxm;
TRUNCATE TABLE gzsz_mx;
TRUNCATE TABLE gzsz_zb;
TRUNCATE TABLE sys_gzzd;

-- Keep only the instruments required by the common launch dataset active.
UPDATE sys_sbdjb SET tybz = 1, zxbz = 0;
UPDATE sys_sbdjb
SET tybz = 0, zxbz = 1
WHERE sbdm IN ('INS001', 'INS002', 'INS003', 'SF-8200', 'FA280', 'BECKMAN', 'PA120', '输血科', '外送检验项目');

SET FOREIGN_KEY_CHECKS = 1;
