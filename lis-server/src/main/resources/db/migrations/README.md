# 数据库迁移脚本测试

目录中的每个 SQL 文件只对应一次数据库改动，不再把所有改动追加到同一个脚本中。

## 命名规则

```text
VyyyyMMddHHmmss__中文说明.sql
yyyyMMddHHmm中文说明.sql
```

例如：

```text
V202609181710__I2900采集器.sql
202609191507尿液分析仪配置.sql
```

## 规则

1. 表结构变更和配置表数据变更都使用相同的迁移目录。
2. 一次需求对应一个文件，禁止修改已经执行过的历史脚本。
3. 脚本必须可重复执行，优先使用 `CREATE TABLE IF NOT EXISTS`、`INSERT ... ON DUPLICATE KEY UPDATE` 和列存在性判断。
4. 文件名按时间顺序排列，部署时按文件名从小到大执行。
5. 新仪器配置、项目、通道值必须放在一个新的迁移文件中。

## 创建脚本

在 `lis-server` 目录执行：

```powershell
.\tools\new-db-migration.ps1 -Name add_instrument_xxx
```

脚本会生成带时间版本的 SQL 文件，但不会自动执行。确认 SQL 内容后再对目标数据库执行。
