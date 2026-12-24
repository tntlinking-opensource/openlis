param(
    [string]$HisHost = '192.168.0.97',
    [int]$HisPort = 1433,
    [string]$HisDatabase = 'Newtouch_Interface',
    [string]$HisUser = 'lis_rn',
    [string]$HisPassword = 'lis_query#123@',
    [string]$MySqlHost = '127.0.0.1',
    [int]$MySqlPort = 3307,
    [string]$MySqlDatabase = 'lisdata',
    [string]$MySqlUser = 'root',
    [string]$MySqlPassword = 'root',
    [string]$DefaultPassword = '123456',
    [string]$OutputDirectory = 'work\backup-20260923-his-sync'
)

$ErrorActionPreference = 'Stop'

$sqlcmd = 'C:\Program Files\Microsoft SQL Server\Client SDK\ODBC\170\Tools\Binn\SQLCMD.EXE'
$mysql = 'C:\Program Files\MySQL\mysql-8.0.44-winx64\mysql-8.0.44-winx64\bin\mysql.exe'
$mysqldump = 'C:\Program Files\MySQL\mysql-8.0.44-winx64\mysql-8.0.44-winx64\bin\mysqldump.exe'

$root = Split-Path -Parent $PSScriptRoot
$outputPath = Join-Path (Resolve-Path (Join-Path $root '..')).Path $OutputDirectory
New-Item -ItemType Directory -Force -Path $outputPath | Out-Null

function SqlText([object]$value) {
    if ($null -eq $value -or [string]::IsNullOrWhiteSpace([string]$value)) {
        return 'NULL'
    }
    return "'" + ([string]$value).Replace("'", "''") + "'"
}

function SqlNumber([object]$value, [string]$fallback = '0') {
    if ($null -eq $value -or [string]::IsNullOrWhiteSpace([string]$value)) {
        return $fallback
    }
    return ([string]$value).Trim()
}

function Export-HisRows([string]$name, [string]$query) {
    $file = Join-Path $outputPath "$name.tsv"
    & $sqlcmd -S "$HisHost,$HisPort" -U $HisUser -P $HisPassword -d $HisDatabase -C `
        -f 65001 -h -1 -W -s "|" -Q "SET NOCOUNT ON; $query" -o $file
    if ($LASTEXITCODE -ne 0) {
        throw "SQL Server export failed: $name"
    }
    return @(Get-Content -LiteralPath $file -Encoding utf8 |
        Where-Object { $_.Trim().Length -gt 0 } |
        ForEach-Object { $_.Trim() })
}

$backupFile = Join-Path $outputPath 'before-his-sync.sql'
$tables = @(
    'sys_czydm', 'sys_czyqx', 'sys_czymkqx', 'sys_kssz',
    'bgxt_xmzh_zb', 'bgxt_xmzh_mx', 'bgxt_xmzh_ygsjsz',
    'bgxt_yqxmzh', 'bgxt_tsxmtat', 'bgxt_his_xm',
    'lis_interface_datasource', 'lis_interface_user',
    'lis_interface_dept', 'lis_interface_combo',
    'lis_interface_order_combo'
)

& $mysqldump -h $MySqlHost -P $MySqlPort -u $MySqlUser "-p$MySqlPassword" `
    --single-transaction --routines --triggers $MySqlDatabase $tables |
    Set-Content -LiteralPath $backupFile -Encoding utf8

$userRows = Export-HisRows 'his-users' @"
SELECT his_user_code, ISNULL(user_account,''), his_user_name, ISNULL(his_dept_code,''),
       ISNULL(pinyin_code,''), ISNULL(title_code,''), ISNULL(workgroup_code,''),
       ISNULL(id_card_no,''), doctor_flag, operator_flag, enabled, update_time
FROM dbo.V_HIS_USER ORDER BY his_user_code;
"@

$deptRows = Export-HisRows 'his-depts' @"
SELECT his_dept_code, his_dept_name, ISNULL(pinyin_code,''), ISNULL(dept_type_code,''),
       dept_type_name, center_flag, enabled, update_time
FROM dbo.V_HIS_DEPT ORDER BY his_dept_code;
"@

$comboRows = Export-HisRows 'his-combos' @"
SELECT his_combo_name, his_combo_code, ISNULL(amount,0), enabled, update_time
FROM dbo.V_HIS_COMBO_PROJECT ORDER BY his_combo_code;
"@

$orderComboRows = Export-HisRows 'his-order-combos' @"
SELECT his_order_no, ISNULL(his_order_item_no,''), his_combo_code, his_combo_name,
       ISNULL(patient_id,''), ISNULL(patient_name,''), ISNULL(gender,''), ISNULL(age,''),
       ISNULL(age_unit,''), ISNULL(visit_type,''), ISNULL(visit_no,''),
       ISNULL(outpatient_no,''), ISNULL(inpatient_no,''), ISNULL(bed_no,''),
       ISNULL(dept_code,''), ISNULL(dept_name,''), ISNULL(doctor_code,''),
       ISNULL(doctor_name,''), ISNULL(specimen_type_code,''), ISNULL(specimen_type,''),
       ISNULL(container_type,''), ISNULL(urgency,0), ISNULL(amount,0),
       application_time, ISNULL(status,''), ISNULL(charge_status,''), update_time
FROM dbo.V_HIS_COMBO_ORDER ORDER BY his_order_no, his_order_item_no;
"@

$sql = New-Object System.Text.StringBuilder
[void]$sql.AppendLine('SET NAMES utf8mb4;')
[void]$sql.AppendLine('START TRANSACTION;')

# Users: keep admin, remove other local users and their permission rows.
[void]$sql.AppendLine("DELETE FROM sys_czyqx WHERE czydm <> 'admin';")
[void]$sql.AppendLine("DELETE FROM sys_czymkqx WHERE czydm <> 'admin';")
[void]$sql.AppendLine("DELETE FROM sys_rysz WHERE rydm <> 'admin';")
[void]$sql.AppendLine("DELETE FROM sys_czydm WHERE czydm <> 'admin';")

foreach ($line in $userRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 12) { continue }
    $code = $f[0].Trim()
    if (-not $code -or $code -eq 'admin') { continue }
    $account = if ($f[1].Trim()) { $f[1].Trim() } else { $code }
    $doctor = if ($f[8].Trim() -eq '1') { 1 } else { 0 }
    $operator = if ($f[9].Trim() -eq '1') { 1 } else { 0 }
    $enabled = if ($f[10].Trim() -eq '1') { 1 } else { 0 }
    $roleId = if ($doctor -eq 1) { 3 } else { 2 }
    [void]$sql.AppendLine(
        "INSERT INTO sys_czydm (czydm,czyxm,pym,ksdm,zcdm,kl,czymm,his_czydm,ysbz,czybz,glybz,sybz,gzzdm,role_id,czysfzhm) VALUES (" +
        "$(SqlText $code),$(SqlText $f[2]),$(SqlText $f[4]),$(SqlText $f[3]),$(SqlText $f[5])," +
        "$(SqlText $DefaultPassword),$(SqlText $DefaultPassword),$(SqlText $account),$doctor,$operator,0,$enabled," +
        "$(SqlText $f[6]),$roleId,$(SqlText $f[7]));"
    )
    [void]$sql.AppendLine(
        "INSERT INTO sys_rysz (rydm,ryxm,pym,ksdm,zxbz,sybz) VALUES (" +
        "$(SqlText $code),$(SqlText $f[2]),$(SqlText $f[4]),$(SqlText $f[3]),1,$enabled);"
    )
}

# Departments: replace local with HIS departments.
[void]$sql.AppendLine('DELETE FROM sys_kssz;')
foreach ($line in $deptRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 8) { continue }
    $enabled = if ($f[6].Trim() -eq '1') { 1 } else { 0 }
    [void]$sql.AppendLine(
        "INSERT INTO sys_kssz (ksdm,ksmc,pym,ksxz,zxbz,sybz) VALUES (" +
        "$(SqlText $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[4])," +
        "$(SqlNumber $f[5]),$enabled);"
    )
}

# Project combinations: match by HIS code first, then name.
# Existing matched rows keep their zhid and detail rows. Unmatched local rows are disabled.
[void]$sql.AppendLine('UPDATE bgxt_xmzh_zb SET sybz = 0, qybz = 0;')
foreach ($line in $comboRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 5) { continue }
    $name = $f[0].Trim()
    $code = $f[1].Trim()
    if (-not $code -or -not $name) { continue }
    $amount = SqlNumber $f[2] '0'
    $enabled = if ($f[3].Trim() -eq '1') { 1 } else { 0 }
    [void]$sql.AppendLine(
        "INSERT INTO bgxt_xmzh_zb (zhmc,pym,zhlx,zxbz,sybz,qybz,his_xmdm,his_zhmc,sfbz) " +
        "SELECT $(SqlText $name),'', 'HIS',1,$enabled,$enabled,$(SqlText $code),$(SqlText $name),$amount " +
        "WHERE NOT EXISTS (SELECT 1 FROM bgxt_xmzh_zb WHERE his_xmdm = $(SqlText $code) OR zhmc = $(SqlText $name));"
    )
    [void]$sql.AppendLine(
        "UPDATE bgxt_xmzh_zb SET zhmc=$(SqlText $name), zhlx='HIS', zxbz=1, sybz=$enabled, qybz=$enabled, " +
        "his_xmdm=$(SqlText $code), his_zhmc=$(SqlText $name), sfbz=$amount " +
        "WHERE his_xmdm = $(SqlText $code) OR zhmc = $(SqlText $name) " +
        "ORDER BY (his_xmdm = $(SqlText $code)) DESC LIMIT 1;"
    )
}

# Recreate interface-management mirror data.
[void]$sql.AppendLine("DELETE FROM lis_interface_user;")
[void]$sql.AppendLine("DELETE FROM lis_interface_dept;")
[void]$sql.AppendLine("DELETE FROM lis_interface_combo;")
[void]$sql.AppendLine("DELETE FROM lis_interface_order_combo;")
[void]$sql.AppendLine("DELETE FROM lis_interface_datasource WHERE source_name = 'Newtouch HIS';")
[void]$sql.AppendLine(
    "INSERT INTO lis_interface_datasource (source_name,db_type,host,port,database_name,username,password," +
    "timeout_seconds,combo_view_name,item_view_name,user_view_name,dept_view_name,patient_view_name," +
    "order_combo_view_name,enabled,last_test_status,last_test_message,last_test_time) VALUES (" +
    "'Newtouch HIS','SQLSERVER',$(SqlText $HisHost),$HisPort,$(SqlText $HisDatabase),$(SqlText $HisUser)," +
    "$(SqlText $HisPassword),15,'V_HIS_COMBO_PROJECT','V_HIS_ITEM_PROJECT','V_HIS_USER','V_HIS_DEPT'," +
    "'V_HIS_PATIENT','V_HIS_COMBO_ORDER',1,'SUCCESS','initialized by sync script',NOW());"
)
[void]$sql.AppendLine('SET @source_id = LAST_INSERT_ID();')

foreach ($line in $userRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 12) { continue }
    $enabled = if ($f[10].Trim() -eq '1') { 1 } else { 0 }
    [void]$sql.AppendLine(
        "INSERT INTO lis_interface_user (source_id,his_user_code,user_account,his_user_name,his_dept_code,his_dept_name," +
        "pinyin_code,title_code,workgroup_code,id_card_no,doctor_flag,operator_flag,enabled,source_update_time) VALUES (" +
        "@source_id,$(SqlText $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[3]),'',$(SqlText $f[4])," +
        "$(SqlText $f[5]),$(SqlText $f[6]),$(SqlText $f[7]),$(SqlNumber $f[8]),$(SqlNumber $f[9]),$enabled,$(SqlText $f[11]));"
    )
}

foreach ($line in $deptRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 8) { continue }
    $enabled = if ($f[6].Trim() -eq '1') { 1 } else { 0 }
    [void]$sql.AppendLine(
        "INSERT INTO lis_interface_dept (source_id,his_dept_code,his_dept_name,pinyin_code,dept_type_code," +
        "dept_type_name,center_flag,enabled,source_update_time) VALUES (" +
        "@source_id,$(SqlText $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[3]),$(SqlText $f[4])," +
        "$(SqlNumber $f[5]),$enabled,$(SqlText $f[7]));"
    )
}

foreach ($line in $comboRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 5) { continue }
    $enabled = if ($f[3].Trim() -eq '1') { 1 } else { 0 }
    [void]$sql.AppendLine(
        "INSERT INTO lis_interface_combo (source_id,his_combo_code,his_combo_name,amount,source_update_time) VALUES (" +
        "@source_id,$(SqlText $f[1]),$(SqlText $f[0]),$(SqlNumber $f[2]),$(SqlText $f[4]));"
    )
}

foreach ($line in $orderComboRows) {
    $f = $line -split '\|'
    if ($f.Count -lt 27) { continue }
    $orderKey = ($f[0].Trim() + '|' + $f[1].Trim())
    [void]$sql.AppendLine(
        "INSERT INTO lis_interface_order_combo (source_id,order_key,his_order_no,his_order_item_no,his_combo_code," +
        "his_combo_name,patient_id,patient_name,gender,age,age_unit,visit_type,visit_no,outpatient_no,inpatient_no," +
        "bed_no,dept_code,dept_name,doctor_code,doctor_name,specimen_type_code,specimen_type,container_type," +
        "urgency,amount,application_time,source_status,source_update_time) VALUES (" +
        "@source_id,$(SqlText $orderKey),$(SqlText $f[0]),$(SqlText $f[1]),$(SqlText $f[2]),$(SqlText $f[3])," +
        "$(SqlText $f[4]),$(SqlText $f[5]),$(SqlText $f[6]),$(SqlText $f[7]),$(SqlText $f[8]),$(SqlText $f[9])," +
        "$(SqlText $f[10]),$(SqlText $f[11]),$(SqlText $f[12]),$(SqlText $f[13]),$(SqlText $f[14]),$(SqlText $f[15])," +
        "$(SqlText $f[16]),$(SqlText $f[17]),$(SqlText $f[18]),$(SqlText $f[19]),$(SqlText $f[20])," +
        "$(SqlNumber $f[21]),$(SqlNumber $f[22]),$(SqlText $f[23]),$(SqlText $f[24]),$(SqlText $f[26]));"
    )
}

[void]$sql.AppendLine('COMMIT;')

$syncSql = Join-Path $outputPath 'sync-his.sql'
Set-Content -LiteralPath $syncSql -Value $sql.ToString() -Encoding utf8

& $mysql -h $MySqlHost -P $MySqlPort -u $MySqlUser "-p$MySqlPassword" --default-character-set=utf8mb4 `
    $MySqlDatabase -e "source $syncSql"
if ($LASTEXITCODE -ne 0) {
    throw 'MySQL sync failed. Restore from before-his-sync.sql if needed.'
}

[pscustomobject]@{
    Backup = $backupFile
    SyncSql = $syncSql
    Users = $userRows.Count
    Departments = $deptRows.Count
    Combos = $comboRows.Count
    OrderCombos = $orderComboRows.Count
} | Format-List
