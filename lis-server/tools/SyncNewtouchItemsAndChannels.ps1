param(
    [string]$HisHost = '192.168.0.97',
    [int]$HisPort = 1433,
    [string]$HisUser = 'lis_rn',
    [string]$HisPassword = 'lis_query#123@',
    [string]$MySqlHost = '127.0.0.1',
    [int]$MySqlPort = 3307,
    [string]$MySqlDatabase = 'lisdata',
    [string]$MySqlUser = 'root',
    [string]$MySqlPassword = 'root',
    [string]$OutputDirectory = 'work\backup-20260923-item-channel-sync',
    [switch]$Apply
)

$ErrorActionPreference = 'Stop'

$sqlcmd = 'C:\Program Files\Microsoft SQL Server\Client SDK\ODBC\170\Tools\Binn\SQLCMD.EXE'
$mysql = 'C:\Program Files\MySQL\mysql-8.0.44-winx64\mysql-8.0.44-winx64\bin\mysql.exe'
$root = Split-Path -Parent $PSScriptRoot
$workspace = (Resolve-Path (Join-Path $root '..')).Path
$outputPath = Join-Path $workspace $OutputDirectory
$releaseSqlPath = Join-Path $workspace 'release\sql\20260923_sync_newtouch_items_and_channels.sql'
New-Item -ItemType Directory -Force -Path $outputPath | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $releaseSqlPath) | Out-Null

function SqlText([object]$value) {
    if ($null -eq $value) { return 'NULL' }
    $text = [string]$value
    if ([string]::IsNullOrWhiteSpace($text)) { return 'NULL' }
    return "'" + $text.Replace("'", "''") + "'"
}

function SqlNumber([object]$value, [string]$fallback = '0') {
    if ($null -eq $value -or [string]::IsNullOrWhiteSpace([string]$value)) { return $fallback }
    return ([string]$value).Trim()
}

function Export-HisRows([string]$name, [string]$database, [string]$query) {
    $file = Join-Path $outputPath "$name.tsv"
    & $sqlcmd -S "$HisHost,$HisPort" -U $HisUser -P $HisPassword -d $database -C `
        -f 65001 -h -1 -W -s "|" -Q "SET NOCOUNT ON; $query" -o $file
    if ($LASTEXITCODE -ne 0) { throw "SQL Server export failed: $name" }
    return @(Get-Content -LiteralPath $file -Encoding utf8 |
        Where-Object { $_.Trim().Length -gt 0 } |
        ForEach-Object { $_.Trim() })
}

$itemRows = Export-HisRows 'his-lab-items' 'NewtouchHIS_Base' @"
SELECT sfxmId, sfxmCode, sfxmmc, ISNULL(py,''), ISNULL(dw,''), ISNULL(dj,0),
       sfdlCode, zt, ISNULL(LastModifyTime, CreateTime)
FROM dbo.xt_sfxm
WHERE sfdlCode = '36'
ORDER BY sfxmId;
"@

$comboItemRows = Export-HisRows 'his-combo-items' 'Newtouch_Interface' @"
SELECT c.his_combo_code, c.his_combo_name, z.ztId, z.ztmc, x.px,
       x.sfxmCode, x.sfxmmc, x.dj, x.dw, x.sfdl
FROM dbo.V_HIS_COMBO_PROJECT c
JOIN Newtouch_CIS.dbo.jyjc_zt z ON z.ztId = c.his_combo_code
JOIN Newtouch_CIS.dbo.jyjc_ztxm x ON x.ztId = z.ztId
WHERE x.sfdl = '36'
ORDER BY z.ztmc, x.px, x.sfxmCode;
"@

if ($itemRows.Count -ne 171) { throw "Expected 171 HIS lab items, got $($itemRows.Count)" }
if ($comboItemRows.Count -ne 48) { throw "Expected 48 HIS combo-item bindings, got $($comboItemRows.Count)" }

$sql = New-Object System.Text.StringBuilder
[void]$sql.AppendLine('SET NAMES utf8mb4;')
[void]$sql.AppendLine("SET collation_connection = 'utf8mb4_unicode_ci';")
[void]$sql.AppendLine('SET SESSION sql_safe_updates = 0;')
[void]$sql.AppendLine('START TRANSACTION;')
[void]$sql.AppendLine('ALTER TABLE sys_cjdzb MODIFY COLUMN xmdm VARCHAR(100) NULL;')
[void]$sql.AppendLine('ALTER TABLE sys_bbzl MODIFY COLUMN bmsm VARCHAR(255) NULL, MODIFY COLUMN pym VARCHAR(255) NULL, MODIFY COLUMN xmzwmc VARCHAR(255) NULL;')
[void]$sql.AppendLine('ALTER TABLE bgxt_xmzh_mx MODIFY COLUMN xmzwmc VARCHAR(255) NULL;')

[void]$sql.AppendLine(@'
CREATE TEMPORARY TABLE tmp_his_items (
    sfxm_id INT PRIMARY KEY,
    sfxm_code VARCHAR(100) NOT NULL,
    sfxm_name VARCHAR(255) NOT NULL,
    pinyin VARCHAR(255) NULL,
    unit VARCHAR(60) NULL,
    price DECIMAL(12,2) NULL,
    fee_category VARCHAR(30) NULL,
    enabled_code VARCHAR(10) NULL,
    update_time DATETIME NULL
) ENGINE=InnoDB;

CREATE TEMPORARY TABLE tmp_his_combo_items (
    combo_code VARCHAR(100) NOT NULL,
    combo_name VARCHAR(255) NULL,
    zt_id VARCHAR(100) NULL,
    zt_name VARCHAR(255) NULL,
    seq INT NULL,
    item_code VARCHAR(100) NOT NULL,
    item_name VARCHAR(255) NULL,
    price DECIMAL(12,2) NULL,
    unit VARCHAR(60) NULL,
    fee_category VARCHAR(30) NULL
) ENGINE=InnoDB;

CREATE TEMPORARY TABLE tmp_old_jyxm AS
SELECT xmid, xmdm, xmzwmc, pym, xmdw, xmjd, xmlx, tybz
FROM sys_jyxm_full;

CREATE TEMPORARY TABLE tmp_old_cjdzb AS
SELECT sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
FROM sys_cjdzb;

CREATE TEMPORARY TABLE tmp_old_xmckz AS
SELECT id, xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid
FROM sys_xmckz;

CREATE TEMPORARY TABLE tmp_old_cjysz_mx AS
SELECT id, cjid, xmid, jyjg, mgd, od, cut_off
FROM sys_cjysz_mx;

CREATE TEMPORARY TABLE tmp_old_jsgs AS
SELECT gs_id, sb_djid, xmid, bds, bdssm
FROM sys_jsgs;
'@)

foreach ($line in $itemRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 9) { continue }
    [void]$sql.AppendLine(
        "INSERT INTO tmp_his_items VALUES (" +
        "$(SqlNumber $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[3])," +
        "$(SqlText $f[4]),$(SqlNumber $f[5]),$(SqlText $f[6]),$(SqlText $f[7]),$(SqlText $f[8]));"
    )
}

foreach ($line in $comboItemRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 10) { continue }
    [void]$sql.AppendLine(
        "INSERT INTO tmp_his_combo_items VALUES (" +
        "$(SqlText $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[3])," +
        "$(SqlNumber $f[4]),$(SqlText $f[5]),$(SqlText $f[6]),$(SqlNumber $f[7]),$(SqlText $f[8]),$(SqlText $f[9]));"
    )
}

[void]$sql.AppendLine(@'
CREATE TEMPORARY TABLE tmp_legacy_alias (
    old_code VARCHAR(100) PRIMARY KEY,
    his_code VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

INSERT INTO tmp_legacy_alias (old_code, his_code) VALUES
('ALT','Y250305008'), ('AST','Y250305009'), ('ALP','Y250305011'),
('TBA','Y250305017'), ('TBIL','Y250305013'), ('DBIL','Y250305015'),
('IBIL','Y250305016'), ('TP','Y17250403017'), ('ALB','Y17250403018'),
('BUN','Y7250307001'), ('UA','Y250305020'), ('CR','Y2503070002'),
('GLU','Y4250302001'), ('TG','Y15001231'), ('TC','Y12370001'),
('HDL-C','Y250305022'), ('LDL-C','Y250305023'), ('LDH','Y250305024'),
('CK','Y250306074'), ('CK-MB','Y250306075'),
('K','Y00000331'), ('NA','Y00000332'), ('CL','Y00000333'), ('ICA','Y00000334'),
('25OHVD','Y99900027'), ('PTH','Y99900028'),
('PCT','Y68250310054'), ('TSH','Y51250310001'), ('FT3','Y51250310014'),
('FT4','Y51250310013_02'), ('T3','Y99900024'), ('T4','Y12545001'),
('TG-AB','Y99900025'), ('TPO-AB','Y99900026'), ('AFP','Y51250404002'),
('CEA','Y250404001_01'), ('PSA','Y99900018'),
('HBSAG','Y12370002'), ('ANTI-HBS','Y12370003'), ('HBEAG','Y12370004'),
('ANTI-HBE','Y12370005'), ('ANTI-HBC','Y12370006'), ('ANTI-HCV','Y00000340'),
('HIV-AB','Y00000341'), ('TP-AB','Y00000339'), ('ABO','Y250306073'),
('RH','Y14545550000'), ('CRP','Y250401025'),
('PT','Y2501450001'), ('APTT','Y00000337'), ('FIB','Y00000338'),
('TT','Y250203035'), ('D-DIMER','Y250203036'), ('FOB','Y6250103002');

CREATE TEMPORARY TABLE tmp_legacy_parent (
    old_code VARCHAR(100) PRIMARY KEY,
    his_code VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

INSERT INTO tmp_legacy_parent (old_code, his_code) VALUES
('GLB','Y17250403017'), ('A/G','Y17250403017'),
('HS-CRP','Y250401025'), ('PH','Y2503041015885'),
('INR','Y2501450001'), ('PTP','Y2501450001'), ('R','Y2501450001'),
('FCOLOR','Y3250103101'), ('FCONS','Y3250103101'), ('FWBC','Y3250103101'),
('FRBC','Y3250103101'), ('FPARA','Y3250103101'), ('FFUNG','Y3250103101');

CREATE TEMPORARY TABLE tmp_global_item_map AS
SELECT
    o.xmid AS old_xmid,
    COALESCE(NULLIF(UPPER(o.xmdm), ''), CONCAT('LEGACY_', o.xmid)) AS old_code,
    CASE WHEN a.his_code IS NOT NULL THEN hi.sfxm_id ELSE 100000 + o.xmid END AS target_xmid,
    CASE WHEN a.his_code IS NOT NULL THEN hi.sfxm_code
         ELSE COALESCE(NULLIF(o.xmdm, ''), CONCAT('LEGACY_', o.xmid)) END AS target_xmdm,
    a.his_code AS direct_his_code,
    p.his_code AS parent_his_code,
    o.xmzwmc AS old_name,
    o.pym AS old_pinyin,
    o.xmdw AS old_unit,
    o.xmjd AS old_precision,
    o.xmlx AS old_type
FROM tmp_old_jyxm o
LEFT JOIN tmp_legacy_alias a
    ON UPPER(COALESCE(o.xmdm, '')) COLLATE utf8mb4_unicode_ci = a.old_code
LEFT JOIN tmp_legacy_parent p
    ON UPPER(COALESCE(o.xmdm, '')) COLLATE utf8mb4_unicode_ci = p.old_code
LEFT JOIN tmp_his_items hi ON hi.sfxm_code = a.his_code;

CREATE TEMPORARY TABLE tmp_channel_target AS
SELECT
    d.sb_djid,
    d.xmid AS old_xmid,
    COALESCE(NULLIF(d.xmdm, ''), j.xmdm, CONCAT('LEGACY_', d.xmid)) AS old_code,
    d.jstdz, d.xdtd, d.xs, d.dyxh, d.yqxmdw, d.xmjc,
    j.xmzwmc AS old_name,
    j.pym AS old_pinyin,
    j.xmdw AS old_unit,
    CASE
        WHEN d.sb_djid IN (6, 7, 2584) THEN NULL
        WHEN d.sb_djid = 42 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci <> 'FOB' THEN NULL
        WHEN d.sb_djid = 2586 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci = 'PH' THEN NULL
        WHEN d.sb_djid = 2587 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci IN ('INR','PTP','R') THEN NULL
        WHEN d.sb_djid = 2585 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci IN ('GLB','A/G') THEN NULL
        WHEN d.sb_djid = 25 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci = 'HS-CRP' THEN NULL
        ELSE a.his_code
    END AS target_his_code,
    CASE
        WHEN d.sb_djid = 7 THEN 'Y250101015'
        WHEN d.sb_djid IN (6, 2584) THEN 'Y250102035'
        WHEN d.sb_djid = 42 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci <> 'FOB' THEN 'Y3250103101'
        WHEN d.sb_djid = 2586 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci = 'PH' THEN 'Y2503041015885'
        WHEN d.sb_djid = 2587 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci IN ('INR','PTP','R') THEN 'Y2501450001'
        WHEN d.sb_djid = 2585 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci IN ('GLB','A/G') THEN 'Y17250403017'
        WHEN d.sb_djid = 25 AND UPPER(COALESCE(d.xmdm, '')) COLLATE utf8mb4_unicode_ci = 'HS-CRP' THEN 'Y250401025'
        ELSE p.his_code
    END AS parent_his_code
FROM tmp_old_cjdzb d
LEFT JOIN tmp_old_jyxm j ON j.xmid = d.xmid
LEFT JOIN tmp_legacy_alias a
    ON UPPER(COALESCE(d.xmdm, j.xmdm, '')) COLLATE utf8mb4_unicode_ci = a.old_code
LEFT JOIN tmp_legacy_parent p
    ON UPPER(COALESCE(d.xmdm, j.xmdm, '')) COLLATE utf8mb4_unicode_ci = p.old_code;

ALTER TABLE tmp_channel_target
    ADD COLUMN new_xmid INT NULL,
    ADD COLUMN new_xmdm VARCHAR(100) NULL;

UPDATE tmp_channel_target t
LEFT JOIN tmp_his_items h ON h.sfxm_code = t.target_his_code
SET t.new_xmid = COALESCE(h.sfxm_id, 1000000 + t.sb_djid * 1000 + t.old_xmid),
    t.new_xmdm = COALESCE(h.sfxm_code, t.old_code);

DELETE mx FROM bgxt_xmzh_mx mx;
DELETE FROM sys_jyxm_full;
DELETE FROM sys_bbzl;
DELETE FROM lis_interface_item
WHERE source_id = (SELECT id FROM lis_interface_datasource WHERE source_name = 'Newtouch HIS' LIMIT 1);

INSERT INTO sys_jyxm_full
(xmid, xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, his_fydm, his_jyxmmc, zsk_xmdm, zsk_xmmc, item_type, lcyy)
SELECT sfxm_id, sfxm_code, sfxm_name, sfxm_name, pinyin, sfxm_code, unit, 3, 0, 0, 1, 0,
       0, 1, 0, price, 0, sfxm_code, sfxm_name, sfxm_code, sfxm_name, 1, 'NEWTOUCH_HIS'
FROM tmp_his_items;

INSERT INTO sys_jyxm_full
(xmid, xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, his_fydm, his_jyxmmc, zsk_xmdm, zsk_xmmc, item_type, lcyy)
SELECT m.target_xmid, m.target_xmdm, m.old_name, m.old_name, m.old_pinyin, m.old_code,
       m.old_unit, COALESCE(m.old_precision, 3), COALESCE(m.old_type, 0), 0, 1, 0,
       1, 0, 0, 0, 0, m.parent_his_code, p.sfxm_name, m.parent_his_code, p.sfxm_name,
       3, 'LOCAL_CHANNEL_ALIAS'
FROM tmp_global_item_map m
LEFT JOIN tmp_his_items p ON p.sfxm_code = m.parent_his_code
WHERE m.direct_his_code IS NULL;

INSERT INTO sys_jyxm_full
(xmid, xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, his_fydm, his_jyxmmc, zsk_xmdm, zsk_xmmc, item_type, lcyy)
SELECT t.new_xmid, t.new_xmdm, t.old_name, t.old_name, t.old_pinyin, t.old_code,
       t.old_unit, 3, 0, 0, 1, 0, 1, 0, 0, 0, 0,
       t.parent_his_code, p.sfxm_name, t.parent_his_code, p.sfxm_name,
       3, 'LOCAL_INSTRUMENT_CHANNEL'
FROM tmp_channel_target t
LEFT JOIN tmp_his_items p ON p.sfxm_code = t.parent_his_code
WHERE t.target_his_code IS NULL
  AND NOT EXISTS (SELECT 1 FROM sys_jyxm_full x WHERE x.xmid = t.new_xmid);

INSERT INTO sys_bbzl
(bmid, bmsm, bm, pym, xmdm, xmzwmc, xmdw, xmdw2, bjzdx, bjzgx, ckzdx, ckzgx, ckz, zxbz, sybz)
SELECT sfxm_id, sfxm_name, sfxm_code, pinyin, sfxm_code, sfxm_name, unit, NULL,
       NULL, NULL, NULL, NULL, NULL, 1, CASE WHEN enabled_code = '1' THEN 1 ELSE 0 END
FROM tmp_his_items;

INSERT INTO sys_bbzl
(bmid, bmsm, bm, pym, xmdm, xmzwmc, xmdw, xmdw2, bjzdx, bjzgx, ckzdx, ckzgx, ckz, zxbz, sybz)
SELECT m.target_xmid, m.old_name, m.target_xmdm, m.old_pinyin, m.target_xmdm,
       m.old_name, m.old_unit, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0
FROM tmp_global_item_map m
WHERE m.direct_his_code IS NULL;

INSERT INTO sys_bbzl
(bmid, bmsm, bm, pym, xmdm, xmzwmc, xmdw, xmdw2, bjzdx, bjzgx, ckzdx, ckzgx, ckz, zxbz, sybz)
SELECT t.new_xmid, t.old_name, t.new_xmdm, t.old_pinyin, t.new_xmdm,
       t.old_name, t.old_unit, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0
FROM tmp_channel_target t
WHERE t.target_his_code IS NULL
  AND NOT EXISTS (SELECT 1 FROM sys_bbzl b WHERE b.bmid = t.new_xmid);

INSERT INTO lis_interface_item
(source_id, his_item_code, his_item_name, his_combo_code, unit, source_update_time, sync_time, extra_json)
SELECT d.id, i.sfxm_code, i.sfxm_name, NULL, i.unit, i.update_time, NOW(),
       JSON_OBJECT('feeCategory', i.fee_category, 'price', i.price)
FROM tmp_his_items i
JOIN lis_interface_datasource d ON d.source_name = 'Newtouch HIS';

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid)
SELECT z.zhid, c.item_code, COALESCE(h.sfxm_name, c.item_name), COALESCE(h.unit, c.unit),
       ROW_NUMBER() OVER (PARTITION BY z.zhid ORDER BY COALESCE(c.seq, 999999), c.item_code),
       h.sfxm_id
FROM tmp_his_combo_items c
JOIN bgxt_xmzh_zb z
    ON CONVERT(z.his_xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci =
       CONVERT(c.combo_code USING utf8mb4) COLLATE utf8mb4_unicode_ci
JOIN tmp_his_items h ON h.sfxm_code = c.item_code
ORDER BY z.zhid, COALESCE(c.seq, 999999), c.item_code;

DELETE FROM sys_cjdzb;
INSERT INTO sys_cjdzb (sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc)
SELECT sb_djid, new_xmid, new_xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
FROM tmp_channel_target;

UPDATE sys_xmckz k
LEFT JOIN tmp_channel_target c ON c.sb_djid = k.sb_djid AND c.old_xmid = k.xmid
LEFT JOIN tmp_global_item_map g ON g.old_xmid = k.xmid
SET k.xmid = COALESCE(c.new_xmid, g.target_xmid),
    k.xmdm = COALESCE(c.new_xmdm, g.target_xmdm)
WHERE COALESCE(c.new_xmid, g.target_xmid) IS NOT NULL;

UPDATE sys_cjysz_mx c
JOIN tmp_channel_target t ON t.sb_djid = 7 AND t.old_xmid = c.xmid
SET c.xmid = t.new_xmid;

UPDATE sys_jsgs g
JOIN tmp_global_item_map m ON m.old_xmid = g.xmid
SET g.xmid = m.target_xmid;

UPDATE bgxt_jyjg j
JOIN tmp_legacy_alias a
    ON UPPER(COALESCE(j.xmdm, '')) COLLATE utf8mb4_unicode_ci = a.old_code
SET j.xmdm = a.his_code;

UPDATE bgxt_jyjglog j
JOIN tmp_global_item_map m ON m.old_xmid = j.xmid
SET j.xmid = m.target_xmid;

UPDATE bgxt_criticalvalue c
JOIN tmp_global_item_map m ON m.old_xmid = c.xmid
SET c.xmid = m.target_xmid;

UPDATE bgxt_tsbbsz t
JOIN tmp_global_item_map m ON m.old_xmid = t.xmid
SET t.xmid = m.target_xmid;

UPDATE bgxt_xmmrz x
JOIN tmp_global_item_map m ON m.old_xmid = x.xmid
SET x.xmid = m.target_xmid;

UPDATE zk_nyzkxm z
JOIN tmp_global_item_map m ON m.old_xmid = z.xmid
SET z.xmid = m.target_xmid;

UPDATE sys_cjysz_settings s
JOIN tmp_global_item_map m ON m.old_xmid = s.xmid
SET s.xmid = m.target_xmid;

UPDATE sys_zkpd p
JOIN tmp_legacy_alias a
    ON UPPER(COALESCE(p.xmdm, '')) COLLATE utf8mb4_unicode_ci = a.old_code
SET p.xmdm = a.his_code;

UPDATE sys_zkjl j
JOIN tmp_legacy_alias a
    ON UPPER(COALESCE(j.xmdm, '')) COLLATE utf8mb4_unicode_ci = a.old_code
SET j.xmdm = a.his_code;

COMMIT;
'@)

Set-Content -LiteralPath $releaseSqlPath -Value $sql.ToString() -Encoding utf8

[pscustomobject]@{
    Sql = $releaseSqlPath
    Items = $itemRows.Count
    ComboBindings = $comboItemRows.Count
    ExportDirectory = $outputPath
} | Format-List

if ($Apply) {
    & $mysql -h $MySqlHost -P $MySqlPort -u $MySqlUser "-p$MySqlPassword" `
        --default-character-set=utf8mb4 $MySqlDatabase -e "source $($releaseSqlPath.Replace('\','/'))"
    if ($LASTEXITCODE -ne 0) { throw 'MySQL migration failed.' }
}
