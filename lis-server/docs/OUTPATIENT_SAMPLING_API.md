# 门诊采样接口说明

## 1. 页面入口

- 前端菜单：`门诊采样`
- 前端路由：`/main/outpatient-sampling`
- 页面组件：`lis-web/src/views/OutpatientSampling.vue`
- 页面 Tab：`扫码采样`、`选择采样`、`采样查询`

## 2. 数据表

新增表：`bgxt_outpatient_sampling`

| 字段 | 说明 |
| --- | --- |
| sample_id | 关联 `bgxt_brxx.brxx_id`，唯一 |
| barcode_no | 标本条码号 |
| sample_status | 0 待采样，1 已采样，2 已审核 |
| collector_code / collector_name | 采样执行人 |
| sampling_time | 采样时间 |
| sample_site | 采样部位 |
| last_action | 最近操作 |
| remark | 备注 |

列表状态优先依据 `bgxt_brxx.ybzt` 计算，保证样本审核后门诊采样页面会显示为“已审核”。

## 3. 接口列表

接口前缀：`/api/outpatient-sampling`

### 3.1 下拉选项

`GET /options`

返回科室、医生、执行人、标本类型和状态。

### 3.2 采样列表

`GET /list`

参数：

| 参数 | 说明 |
| --- | --- |
| beginDate / endDate | 申请日期范围 |
| deptCode | 申请科室 |
| doctorCode | 申请医生 |
| collectorCode | 采样执行人 |
| specimenType | 标本类型 |
| sampleStatus | 0 待采样，1 已采样，2 已审核 |
| patientKeyword | 患者姓名或就诊号 |
| patientId | 患者 ID |
| barcode | 条码号 |
| includeInvalid | 是否显示作废样本 |

返回数据中的 `statistics` 包含 `pending`、`sampled`、`audited`。

### 3.3 扫码识别

`GET /scan?barcode=条码号`

返回条码对应的门诊样本信息。非门诊样本或条码不存在时返回业务错误。

### 3.4 采样登记

`POST /sampling`

```json
{
  "sampleIds": [101, 102],
  "collectorCode": "admin",
  "collectorName": "系统管理员",
  "samplingTime": "2026-09-11 16:20:00",
  "sampleSite": "门诊采血室",
  "remark": ""
}
```

更新 `bgxt_brxx.ybzt = 1`，写入门诊采样扩展表和状态日志。

### 3.5 修改采样登记

`PUT /{sampleId}/registration`

可修改执行人、采样时间、采样部位和备注。

### 3.6 样本详情

`GET /{sampleId}/details`

返回三部分数据：

- `orders`：医嘱/检验项目明细
- `processes`：标本状态进程
- `standards`：标本采集规范

## 4. 页面功能

### 扫码采样

- 扫码枪读取条码并回车
- 可配置扫码后直接完成采样登记
- 展示患者、条码、标本类型、送检项目和采样状态
- 保留本次扫码记录

### 选择采样

- 默认查询当天待采样门诊标本
- 支持科室、医生、标本类型、患者和患者 ID 筛选
- 支持勾选多条后批量采样登记
- 支持批量补打条码

### 采样查询

- 按日期、科室、医生、执行人、标本类型和状态查询
- 底部显示待采样、已采样、已审核数量
- 右侧展示医嘱明细、标本进程、采集规范
- 支持采样登记、打印条码、修改登记和打印报告
