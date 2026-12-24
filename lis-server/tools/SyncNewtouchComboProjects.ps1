param(
    [string]$HisHost = '192.168.0.97',
    [int]$HisPort = 1433,
    [string]$HisUser = 'lis_rn',
    [string]$HisPassword = 'lis_query#123@',
    [string]$HisDatabase = 'Newtouch_Interface',
    [string]$MySqlHost = '192.168.0.97',
    [int]$MySqlPort = 3306,
    [string]$MySqlDatabase = 'lisdata',
    [string]$MySqlUser = 'root',
    [string]$MySqlPassword = 'Lis_1234',
    [string]$OutputDirectory = 'work\his-combo-project-sync',
    [switch]$CleanupDuplicates,
    [switch]$Apply
)

$ErrorActionPreference = 'Stop'

$sqlcmd = 'C:\Program Files\Microsoft SQL Server\Client SDK\ODBC\170\Tools\Binn\SQLCMD.EXE'
$mysql = 'C:\Program Files\MySQL\mysql-8.0.44-winx64\mysql-8.0.44-winx64\bin\mysql.exe'
$root = Split-Path -Parent $PSScriptRoot
$workspace = (Resolve-Path (Join-Path $root '..')).Path
$outputPath = Join-Path $workspace $OutputDirectory
$sqlPath = Join-Path $outputPath 'sync-newtouch-combo-projects.sql'
New-Item -ItemType Directory -Force -Path $outputPath | Out-Null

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

$comboRows = Export-HisRows 'his-combos' $HisDatabase @"
SELECT c.his_combo_code, c.his_combo_name, ISNULL(c.amount,0), ISNULL(c.enabled,1),
       ISNULL(CONVERT(varchar(23), c.update_time, 121), ''),
       ISNULL(MAX(z.jclx), '')
FROM dbo.V_HIS_COMBO_PROJECT c
LEFT JOIN Newtouch_CIS.dbo.jyjc_zt z ON z.ztId = c.his_combo_code
GROUP BY c.his_combo_code, c.his_combo_name, c.amount, c.enabled, c.update_time
ORDER BY c.his_combo_name, c.his_combo_code;
"@

$comboItemRows = Export-HisRows 'his-combo-items' $HisDatabase @"
SELECT c.his_combo_code, c.his_combo_name, z.ztId, z.ztmc, x.px,
       x.sfxmCode, x.sfxmmc, x.dj, x.dw, x.sfdl
FROM dbo.V_HIS_COMBO_PROJECT c
JOIN Newtouch_CIS.dbo.jyjc_zt z ON z.ztId = c.his_combo_code
JOIN Newtouch_CIS.dbo.jyjc_ztxm x ON x.ztId = z.ztId
WHERE x.sfdl = '36'
ORDER BY z.ztmc, x.px, x.sfxmCode;
"@

if ($itemRows.Count -eq 0) { throw 'No HIS laboratory fee items were exported.' }
if ($comboRows.Count -eq 0) { throw 'No HIS combination projects were exported.' }
if ($comboItemRows.Count -eq 0) { throw 'No HIS combination item bindings were exported.' }

$itemCodes = @{}
foreach ($line in $itemRows) {
    $fields = $line -split '\|'
    if ($fields.Count -lt 9) { throw "Invalid HIS item row: $line" }
    $itemCodes[$fields[1]] = $true
}

$comboCodes = @{}
foreach ($line in $comboRows) {
    $fields = $line -split '\|'
    if ($fields.Count -lt 6) { throw "Invalid HIS combination row: $line" }
    $comboCodes[$fields[0]] = $true
}

foreach ($line in $comboItemRows) {
    $fields = $line -split '\|'
    if ($fields.Count -lt 10) { throw "Invalid HIS combination item row: $line" }
    if (-not $comboCodes.ContainsKey($fields[0])) { throw "Combination item references unknown combo: $($fields[0])" }
    if (-not $itemCodes.ContainsKey($fields[5])) { throw "Combination item references unknown item: $($fields[5])" }
}

$sql = New-Object System.Text.StringBuilder
[void]$sql.AppendLine('SET NAMES utf8mb4;')
[void]$sql.AppendLine("SET collation_connection = 'utf8mb4_unicode_ci';")
[void]$sql.AppendLine('SET SESSION sql_safe_updates = 0;')
[void]$sql.AppendLine('START TRANSACTION;')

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
    update_time DATETIME NULL,
    UNIQUE KEY uk_tmp_his_item_code (sfxm_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TEMPORARY TABLE tmp_his_combos (
    combo_code VARCHAR(100) PRIMARY KEY,
    combo_name VARCHAR(255) NOT NULL,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    update_time DATETIME NULL,
    combo_type VARCHAR(30) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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
    fee_category VARCHAR(30) NULL,
    KEY idx_tmp_combo_code (combo_code),
    KEY idx_tmp_item_code (item_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
'@)

foreach ($line in $itemRows) {
    $fields = $line -split '\|'
    [void]$sql.AppendLine(
        "INSERT INTO tmp_his_items VALUES (" +
        "$(SqlNumber $fields[0]),$(SqlText $fields[1]),$(SqlText $fields[2]),$(SqlText $fields[3])," +
        "$(SqlText $fields[4]),$(SqlNumber $fields[5]),$(SqlText $fields[6]),$(SqlText $fields[7]),$(SqlText $fields[8]));"
    )
}

foreach ($line in $comboRows) {
    $fields = $line -split '\|'
    [void]$sql.AppendLine(
        "INSERT INTO tmp_his_combos VALUES (" +
        "$(SqlText $fields[0]),$(SqlText $fields[1]),$(SqlNumber $fields[2]),$(SqlNumber $fields[3])," +
        "$(SqlText $fields[4]),$(SqlText $fields[5]));"
    )
}

foreach ($line in $comboItemRows) {
    $fields = $line -split '\|'
    [void]$sql.AppendLine(
        "INSERT INTO tmp_his_combo_items VALUES (" +
        "$(SqlText $fields[0]),$(SqlText $fields[1]),$(SqlText $fields[2]),$(SqlText $fields[3])," +
        "$(SqlNumber $fields[4]),$(SqlText $fields[5]),$(SqlText $fields[6]),$(SqlNumber $fields[7])," +
        "$(SqlText $fields[8]),$(SqlText $fields[9]));"
    )
}

if ($CleanupDuplicates) {
    [void]$sql.AppendLine(@'
CREATE TEMPORARY TABLE tmp_mx_referenced_ids (id INT PRIMARY KEY) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_mx_referenced_ids (id)
SELECT xmid FROM bgxt_xmmrz WHERE xmid IS NOT NULL
UNION SELECT xmid FROM sys_cjysz_settings WHERE xmid IS NOT NULL
UNION SELECT xmid FROM zk_nyzkxm WHERE xmid IS NOT NULL
UNION SELECT xmid FROM bgxt_CriticalValue WHERE xmid IS NOT NULL
UNION SELECT xmid FROM bgxt_jyjglog WHERE xmid IS NOT NULL
UNION SELECT xmid FROM bgxt_tsbbsz WHERE xmid IS NOT NULL
UNION SELECT xmid FROM bgxt_xmssyq WHERE xmid IS NOT NULL;

DELETE mx
FROM bgxt_xmzh_mx mx
LEFT JOIN bgxt_xmzh_zb z ON z.zhid = mx.zhid
LEFT JOIN tmp_mx_referenced_ids r ON r.id = mx.id
WHERE z.zhid IS NULL
  AND r.id IS NULL;

CREATE TEMPORARY TABLE tmp_detail_dedup AS
SELECT mx.id,
       ROW_NUMBER() OVER (
           PARTITION BY mx.zhid, COALESCE(mx.xmid, 0), COALESCE(mx.xmdm, ''),
                        COALESCE(mx.xmzwmc, ''), COALESCE(mx.xmdw, '')
           ORDER BY CASE WHEN r.id IS NULL THEN 1 ELSE 0 END, mx.id
       ) AS row_no
FROM bgxt_xmzh_mx mx
JOIN bgxt_xmzh_zb z ON z.zhid = mx.zhid
LEFT JOIN tmp_mx_referenced_ids r ON r.id = mx.id;

DELETE mx
FROM bgxt_xmzh_mx mx
JOIN tmp_detail_dedup d ON d.id = mx.id
LEFT JOIN tmp_mx_referenced_ids r ON r.id = mx.id
WHERE d.row_no > 1
  AND r.id IS NULL;

CREATE TEMPORARY TABLE tmp_combo_keep (
    zhmc VARCHAR(100) COLLATE utf8mb4_unicode_ci,
    keep_zhid INT
) ENGINE=InnoDB;

INSERT INTO tmp_combo_keep (zhmc, keep_zhid)
SELECT z.zhmc,
       COALESCE(
           MIN(CASE WHEN EXISTS (
               SELECT 1 FROM bgxt_xmzh_mx mx WHERE mx.zhid = z.zhid
           ) THEN z.zhid END),
           MIN(CASE WHEN EXISTS (
               SELECT 1 FROM bgxt_yqxmzh y WHERE y.zhid = z.zhid
           ) THEN z.zhid END),
           MIN(z.zhid)
       ) AS keep_zhid
FROM bgxt_xmzh_zb z
WHERE (z.his_xmdm IS NULL OR z.his_xmdm = '')
  AND z.zhmc IS NOT NULL
  AND z.zhmc <> ''
  AND z.zhmc <> '停用'
GROUP BY z.zhmc
HAVING COUNT(*) > 1;

DELETE z
FROM bgxt_xmzh_zb z
JOIN tmp_combo_keep k ON k.zhmc = z.zhmc
WHERE z.zhid <> k.keep_zhid
  AND (z.his_xmdm IS NULL OR z.his_xmdm = '')
  AND NOT EXISTS (SELECT 1 FROM bgxt_his_xm t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_jyjg t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_yqxmzh t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM gzsz_zhxm t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_bgmb t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_tsxmtat t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_xmssyq t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_xmzh_ygsjsz t WHERE t.zhid = z.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_zhbbys t WHERE t.zhid = z.zhid);
'@)
}

$sql.AppendLine("INSERT INTO lis_interface_datasource (source_name, db_type, host, port, database_name, username, password, timeout_seconds, combo_view_name, item_view_name, user_view_name, dept_view_name, patient_view_name, order_combo_view_name, enabled, last_test_status, last_test_message, last_test_time) SELECT 'Newtouch HIS', 'SQLSERVER', $(SqlText $HisHost), $HisPort, $(SqlText $HisDatabase), $(SqlText $HisUser), $(SqlText $HisPassword), 15, 'V_HIS_COMBO_PROJECT', 'V_HIS_ITEM_PROJECT', 'V_HIS_USER', 'V_HIS_DEPT', 'V_HIS_PATIENT', 'V_HIS_COMBO_ORDER', 1, 'SUCCESS', 'initialized by combo sync', NOW() WHERE NOT EXISTS (SELECT 1 FROM lis_interface_datasource WHERE source_name = 'Newtouch HIS');") | Out-Null
$sql.AppendLine("UPDATE lis_interface_datasource SET db_type='SQLSERVER', host=$(SqlText $HisHost), port=$HisPort, database_name=$(SqlText $HisDatabase), username=$(SqlText $HisUser), password=$(SqlText $HisPassword), timeout_seconds=15, combo_view_name='V_HIS_COMBO_PROJECT', item_view_name='V_HIS_ITEM_PROJECT', user_view_name='V_HIS_USER', dept_view_name='V_HIS_DEPT', patient_view_name='V_HIS_PATIENT', order_combo_view_name='V_HIS_COMBO_ORDER', enabled=1, last_test_status='SUCCESS', last_test_message='updated by combo sync', last_test_time=NOW() WHERE source_name='Newtouch HIS';") | Out-Null

[void]$sql.AppendLine(@'
UPDATE sys_jyxm_full j
JOIN tmp_his_items i ON j.xmdm = i.sfxm_code
SET j.xmzwmc = i.sfxm_name,
    j.pym = COALESCE(NULLIF(i.pinyin, ''), j.pym),
    j.qtdm = i.sfxm_code,
    j.xmjd = 3,
    j.xmlx = 0,
    j.jsbz = 0,
    j.xs = 1,
    j.sjxhl = 0,
    j.tybz = CASE WHEN i.enabled_code = '1' THEN 0 ELSE 1 END,
    j.dybz = 1,
    j.zsbz = 0,
    j.sfbz = i.price,
    j.gzl = 0,
    j.his_fydm = i.sfxm_code,
    j.his_jyxmmc = i.sfxm_name,
    j.zsk_xmdm = i.sfxm_code,
    j.zsk_xmmc = i.sfxm_name,
    j.item_type = 1,
    j.lcyy = 'NEWTOUCH_HIS';

INSERT INTO sys_jyxm_full
(xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, his_fydm, his_jyxmmc, zsk_xmdm, zsk_xmmc, item_type, lcyy)
SELECT i.sfxm_code, i.sfxm_name, i.sfxm_code, i.pinyin, i.sfxm_code, '', 3, 0, 0, 1, 0,
       CASE WHEN i.enabled_code = '1' THEN 0 ELSE 1 END, 1, 0, i.price, 0,
       i.sfxm_code, i.sfxm_name, i.sfxm_code, i.sfxm_name, 1, 'NEWTOUCH_HIS'
FROM tmp_his_items i
WHERE NOT EXISTS (
    SELECT 1 FROM sys_jyxm_full j WHERE j.xmdm = i.sfxm_code
);

CREATE TEMPORARY TABLE tmp_item_map AS
SELECT i.sfxm_code, MIN(j.xmid) AS xmid
FROM tmp_his_items i
JOIN sys_jyxm_full j ON j.xmdm = i.sfxm_code
GROUP BY i.sfxm_code;

INSERT INTO bgxt_xmzh_zb
(zhmc, pym, zhlx, zxbz, sybz, his_xmdm, his_zhmc, sfbz, gzl, qybz, get_sample_from_his)
SELECT c.combo_name, NULL, c.combo_type, 1,
       CASE WHEN c.enabled = 1 THEN 1 ELSE 0 END,
       c.combo_code, c.combo_name, c.amount, 0,
       CASE WHEN c.enabled = 1 THEN 1 ELSE 0 END, 0
FROM tmp_his_combos c
WHERE NOT EXISTS (
    SELECT 1 FROM bgxt_xmzh_zb z WHERE z.his_xmdm = c.combo_code
);

UPDATE bgxt_xmzh_zb z
JOIN tmp_his_combos c ON z.his_xmdm = c.combo_code
SET z.zhmc = c.combo_name,
    z.zhlx = COALESCE(NULLIF(c.combo_type, ''), z.zhlx),
    z.zxbz = 1,
    z.sybz = CASE WHEN c.enabled = 1 THEN 1 ELSE 0 END,
    z.his_zhmc = c.combo_name,
    z.sfbz = c.amount,
    z.gzl = 0,
    z.qybz = CASE WHEN c.enabled = 1 THEN 1 ELSE 0 END;

DELETE legacy
FROM bgxt_xmzh_zb legacy
JOIN bgxt_xmzh_zb mapped
    ON mapped.zhmc = legacy.zhmc
   AND mapped.zhid <> legacy.zhid
   AND mapped.his_xmdm IS NOT NULL
   AND mapped.his_xmdm <> ''
WHERE (legacy.his_xmdm IS NULL OR legacy.his_xmdm = '')
  AND NOT EXISTS (SELECT 1 FROM bgxt_xmzh_mx t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_his_xm t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_jyjg t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_yqxmzh t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM gzsz_zhxm t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_bgmb t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_tsxmtat t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_xmssyq t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_xmzh_ygsjsz t WHERE t.zhid = legacy.zhid)
  AND NOT EXISTS (SELECT 1 FROM bgxt_zhbbys t WHERE t.zhid = legacy.zhid);

CREATE TEMPORARY TABLE tmp_multi_item_combos (
    combo_code VARCHAR(100) PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_multi_item_combos (combo_code)
SELECT combo_code
FROM tmp_his_combo_items
GROUP BY combo_code
HAVING COUNT(DISTINCT item_code) > 1;

DELETE mx
FROM bgxt_xmzh_mx mx
JOIN bgxt_xmzh_zb z ON z.zhid = mx.zhid
JOIN tmp_multi_item_combos mc ON mc.combo_code = z.his_xmdm;

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid)
SELECT z.zhid, i.sfxm_code, i.sfxm_name, COALESCE(NULLIF(j.xmdw, ''), ''), ci.seq, m.xmid
FROM tmp_his_combo_items ci
JOIN tmp_multi_item_combos mc ON mc.combo_code = ci.combo_code
JOIN tmp_his_items i ON i.sfxm_code = ci.item_code
JOIN tmp_item_map m ON m.sfxm_code = ci.item_code
JOIN sys_jyxm_full j ON j.xmid = m.xmid
JOIN bgxt_xmzh_zb z ON z.his_xmdm = ci.combo_code
ORDER BY z.zhid, COALESCE(ci.seq, 999999), ci.item_code;

INSERT INTO lis_interface_combo
(source_id, his_combo_code, his_combo_name, amount, source_update_time, sync_time, extra_json)
SELECT d.id, c.combo_code, c.combo_name, c.amount, c.update_time, NOW(),
       JSON_OBJECT('enabled', c.enabled, 'comboType', c.combo_type)
FROM tmp_his_combos c
JOIN lis_interface_datasource d ON d.source_name = 'Newtouch HIS'
ON DUPLICATE KEY UPDATE
    his_combo_name = VALUES(his_combo_name),
    amount = VALUES(amount),
    source_update_time = VALUES(source_update_time),
    sync_time = NOW(),
    extra_json = VALUES(extra_json);

INSERT INTO lis_interface_item
(source_id, his_item_code, his_item_name, his_combo_code, unit, source_update_time, sync_time, extra_json)
SELECT d.id, i.sfxm_code, i.sfxm_name, NULL, i.unit, i.update_time, NOW(),
       JSON_OBJECT('feeCategory', i.fee_category, 'price', i.price)
FROM tmp_his_items i
JOIN lis_interface_datasource d ON d.source_name = 'Newtouch HIS'
ON DUPLICATE KEY UPDATE
    his_item_name = VALUES(his_item_name),
    unit = VALUES(unit),
    source_update_time = VALUES(source_update_time),
    sync_time = NOW(),
    extra_json = VALUES(extra_json);

COMMIT;
'@)

Set-Content -LiteralPath $sqlPath -Value $sql.ToString() -Encoding utf8

[pscustomobject]@{
    Sql = $sqlPath
    Items = $itemRows.Count
    Combos = $comboRows.Count
    ComboBindings = $comboItemRows.Count
    ExportDirectory = $outputPath
} | Format-List

if ($Apply) {
    & $mysql -h $MySqlHost -P $MySqlPort -u $MySqlUser "-p$MySqlPassword" `
        --default-character-set=utf8mb4 $MySqlDatabase -e "source $($sqlPath.Replace('\','/'))"
    if ($LASTEXITCODE -ne 0) { throw 'MySQL combo project sync failed.' }
}
