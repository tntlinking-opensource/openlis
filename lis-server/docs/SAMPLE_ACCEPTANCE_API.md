# 样本核收接口说明

## 页面

- 菜单：样本核收
- 路由：`/main/sample-accept`
- 前端页面：`lis-web/src/views/SampleAccept.vue`
- Tab：样本接收、样本拒收、接收清单

## 数据库

### 接收记录 `bgxt_sample_receive_record`

保存样本接收结果，关键字段：

- `brxx_id`：关联标本
- `barcode`、`sample_no`：条码号和标本编号
- `patient_id`、`patient_name`：患者信息
- `project_name`、`sample_type`：项目和标本类型
- `instrument_id`、`instrument_name`：自动上机仪器
- `receive_time`、`receiver_code`、`receiver_name`：接收信息
- `canceled`、`cancel_time`、`cancel_reason`：取消签收信息

### 拒收扩展 `bgxt_sample_reject_detail`

关联现有 `bgxt_sample_reject`，补充：

- 不合格大类、不合格类型、具体原因
- 临床通知人、实验室原因标记
- 所属组别、拒收人、处理措施
- `photo_name`、`photo_data`：拒收采集照片

## 接口

接口前缀：`/api/sample-acceptance`

### 扫码查询

`GET /scan?barcode=条码号`

### 样本接收

`POST /receive`

```json
{
  "barcode": "TM20260310003",
  "autoInstrument": true,
  "instrumentId": 1,
  "receiverCode": "admin",
  "receiverName": "系统管理员"
}
```

### 今日已核收列表

`GET /accepted-list`

参数：`beginDate`、`endDate`。

### 接收清单

`GET /receive-list`

参数：

- `beginDate`、`endDate`
- `deptCode`
- `groupName`
- `instrumentId`
- `keyword`
- `chargeItem`
- `status`：`received` 或 `canceled`
- `externalOnly`

### 取消签收

`POST /cancel-receive`

```json
{
  "ids": [1, 2],
  "reason": "误接收",
  "operatorCode": "admin"
}
```

### 样本拒收

`POST /reject`

请求体包含条码、拒收分类、具体原因、通知人、组别、处理措施、拒收人和照片数据。

### 拒收列表

`GET /rejected-list`

参数：`beginDate`、`endDate`、`keyword`。

### 拒收照片

`GET /reject-photo/{rejectId}`

### 下拉选项

`GET /options`

返回仪器、科室、工作组、不合格分类、不合格类型和处理措施。
