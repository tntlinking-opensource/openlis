# 患者申请单接口说明

## 页面

- 菜单：患者申请单
- 路由：`/main/patient-application`
- 前端页面：`lis-web/src/views/PatientApplication.vue`

## 数据库

### 主表 `bgxt_patient_application`

保存患者基础信息和申请单信息，关键字段：

- `id`：主键
- `application_no`：申请单号
- `visit_type`：就诊类别
- `id_type`、`id_number`：证件信息
- `patient_name`、`gender`、`age`：患者信息
- `phone`、`primary_diagnosis`、`attention`：联系方式和诊断信息
- `outpatient_no`、`inpatient_no`：门诊号、住院号
- `application_time`：申请时间

### 明细表 `bgxt_patient_application_item`

保存申请单项目，和主表是一对多关系，关键字段：

- `application_id`：关联主表 `id`
- `combo_id`：关联现有项目组合 `bgxt_xmzh_zb.zhid`
- `project_name`：项目名称
- `specimen_type`：标本种类
- `urgent`：是否紧急
- `project_code`：项目代码
- `status_code`：状态编码
- `amount`：金额
- `print_barcode`：待打印条码状态

## 接口

接口前缀：`/api/patient-application`

### 申请单列表

`GET /list`

参数：

- `beginDate`、`endDate`：申请时间范围
- `keyword`：申请单号、姓名、患者ID、门诊号或住院号

### 新增或修改申请单

`POST /save`

请求体包含主表字段。存在 `id` 时执行修改，不存在 `id` 时新增。

### 删除申请单

`DELETE /{id}`

同时删除主表和对应项目明细。

### 查询申请单项目

`GET /{applicationId}/items`

### 添加申请项目

`POST /{applicationId}/items`

```json
{
  "comboIds": [1, 2, 3]
}
```

### 删除申请项目

`DELETE /items/{itemId}`

### 修改待打印条码状态

`PUT /items/{itemId}/print-barcode`

```json
{
  "enabled": 1
}
```

### 可添加项目组合

`GET /combos`

参数：

- `applicationId`：用于排除已经添加的项目
- `category`：项目分类
- `keyword`：项目名称或项目代码

### 项目分类

`GET /combo-categories`
