# 住院采样接口说明

## 1. 页面入口

- 前端菜单：`住院采样`
- 前端路由：`/main/inpatient-sampling`
- 页面组件：`lis-web/src/views/InpatientSampling.vue`
- 页面内两个 Tab：`申请单项目`、`已开申请单列表`

## 2. 数据表

### 2.1 HIS 住院申请中间表

`his_inpatient_application_stage`

HIS 接口程序负责将住院检验医嘱写入此表。关键字段：

| 字段 | 说明 |
| --- | --- |
| application_no | HIS 申请单号，唯一 |
| patient_id | 患者唯一 ID |
| visit_no | 就诊号/住院号 |
| patient_name | 患者姓名 |
| bed_no | 床号 |
| gender | 性别 |
| age / age_unit | 年龄和单位 |
| specimen_type_code / specimen_type | 标本类型代码和名称 |
| container_type | 样本容器 |
| test_items | 送检项目 |
| special_disease | 特殊疾病 |
| id_card | 身份证号 |
| dept_code / dept_name | 申请科室 |
| doctor_code / doctor_name | 申请医生 |
| application_time | 医嘱开立时间 |
| urgency | 0 普通，2 急查，3 危急 |
| external_flag | 1 表示外送 |
| invalid_flag | 1 表示作废 |

### 2.2 LIS 住院申请主表

`bgxt_inpatient_application`

此表保存 LIS 查询列表、条码、采样登记和状态流转数据。

| 字段 | 说明 |
| --- | --- |
| sample_id | 关联 `bgxt_brxx.brxx_id` |
| barcode_no | 标本条码号 |
| sample_status | 0 待采样，1 已采样，2 已审核 |
| sampler_code / sampler_name | 执行人 |
| sampling_time | 采样时间 |
| container_type | 样本容器 |
| invalid_flag | 申请单作废标记 |

HIS 同步时会根据 `application_no` 更新申请信息，不会覆盖 LIS 已生成的条码、样本关联和采样状态。

## 3. HIS 同步方式

推荐流程：

1. HIS 接口程序将最新住院检验医嘱写入 `his_inpatient_application_stage`。
2. LIS 页面点击“同步”。
3. 后端接口执行可选 HIS 存储过程，然后从中间表增量写入 `bgxt_inpatient_application`。

可选存储过程配置：

```sql
INSERT INTO sys_xtsz (xtsz_key, xtsz_value, xtsz_desc)
VALUES ('his_inpatient_sync_procedure', 'his_sync_inpatient_applications', '住院检验申请HIS同步存储过程名称')
ON DUPLICATE KEY UPDATE xtsz_value = VALUES(xtsz_value);
```

存储过程约定无参数，负责从 HIS 数据库获取申请单并写入中间表：

```sql
CALL his_sync_inpatient_applications();
```

如果未配置存储过程，系统仍会从 `his_inpatient_application_stage` 同步；中间表没有数据时，会兼容同步现有 `bgxt_brxx` 中的住院样本。

## 4. 接口列表

所有接口以 `/api/inpatient-sampling` 为前缀。

### 4.1 下拉选项

`GET /options`

返回申请科室、申请医生、执行人、标本类型和状态选项。

### 4.2 申请单项目查询

`GET /applications`

参数：

| 参数 | 必填 | 说明 |
| --- | --- | --- |
| beginDate | 是 | 申请开始日期，格式 `yyyy-MM-dd` |
| endDate | 是 | 申请结束日期，格式 `yyyy-MM-dd` |
| deptCode | 否 | 申请科室 |
| doctorCode | 否 | 申请医生 |
| specimenTypeCode | 否 | 标本类型 |
| patientKeyword | 否 | 患者姓名或就诊号模糊查询 |
| patientId | 否 | 患者 ID 精准查询 |
| showInvalid | 否 | 是否显示作废申请单 |

### 4.3 已开申请单列表查询

`GET /sampling-applications`

参数在申请单查询基础上增加：

| 参数 | 说明 |
| --- | --- |
| samplerCode | 执行人 |
| sampleStatus | 0 待采样，1 已采样，2 已审核 |

响应中的 `statistics` 返回当前筛选条件下的 `pending`、`sampled`、`audited` 数量。

### 4.4 HIS 同步

`POST /sync`

请求体可传当前申请时间范围及其他筛选条件。响应包含 `syncedRows`、`procedure`、`source` 和提示信息。

### 4.5 条码打印

`POST /print-barcodes`

请求：

```json
{
  "ids": [1, 2, 3]
}
```

响应为可打印 PDF。接口会为尚未生成样本的申请单创建 `bgxt_brxx` 记录并生成住院条码。

### 4.6 采样登记

`POST /{id}/register`

请求：

```json
{
  "samplerCode": "admin",
  "samplerName": "系统管理员",
  "samplingTime": "2026-09-11 15:30:00"
}
```

状态更新为 `1`（已采样）。

### 4.7 扫码登记

`POST /scan-register`

请求：

```json
{
  "barcode": "ZY202609110001",
  "samplerCode": "admin",
  "samplerName": "系统管理员",
  "samplingTime": "2026-09-11 15:30:00"
}
```

### 4.8 修改登记

`PUT /{id}/registration`

可修改执行人、采样时间、样本容器、备注和状态。

### 4.9 手工拆管

`POST /{id}/split-tubes`

请求：

```json
{
  "tubeCount": 3
}
```

原申请单保留，另外生成 `tubeCount - 1` 条拆分申请单和对应条码。

### 4.10 追加项目

`POST /{id}/items`

请求：

```json
{
  "items": "糖化血红蛋白、胰岛素"
}
```

### 4.11 打印报告入口

`GET /{id}/report`

仅已审核标本可调用。响应中的 `url` 指向现有检验报告页面：

`/api/sample/report/{sampleId}`

## 5. 状态说明

| sample_status | 页面显示 | 业务含义 |
| --- | --- | --- |
| 0 | 待采样 | 已开单/已打印条码，尚未完成采样 |
| 1 | 已采样 | 护士完成采样登记或扫码登记 |
| 2 | 已审核 | 检验结果完成审核，可打印报告 |

申请单作废使用独立的 `invalid_flag`，不会覆盖采样状态。
