# 服务启动与数据库初始化指南

## 1. 环境要求

- JDK 17+，并正确配置 `JAVA_HOME`（编译要求）
- Maven 3.6+，并加入 PATH
- Node.js 18+ / npm 9+（低于此版本前端构建会失败）
- MySQL 5.7+ / 8.0（推荐 8.0）
- 后端端口：`8080`，context-path `/api`
- 前端端口：`3000`，`/api` 代理到 `http://localhost:8080`

> 下文示例中的数据库端口、账号密码请按客户实际环境填写，不要照搬默认值。

## 2. 改数据库配置

编辑 `lis-server/src/main/resources/application-local.yml`，把端口和密码改成本机实际值：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://<数据库地址>:<端口>/lisdata?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: <数据库账号>
    password: <数据库密码>
```

注意：`application.yml` 主文件里也有一份 `localhost:3307 / root/root` 的 datasource，`local` profile 激活时会被上面的配置覆盖。服务器部署用 `application-prod.yml`，并通过 `--spring.profiles.active=prod` 激活。

## 3. 初始化数据库（全新环境必须做一次）

程序启动时**不会**自动建表或灌数据（`spring.sql.init.mode: never`），必须按顺序手动执行：

```bash
# 在项目根目录（含 lis-server / lis-web 的目录）执行

# 建库
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS lisdata DEFAULT CHARSET utf8mb4;"

# 建表 + 基础数据
mysql -uroot -p lisdata < lis-server/src/main/resources/schema.sql

# 字典数据（幂等，可重复执行）
mysql -uroot -p lisdata < lis-server/src/main/resources/db/common_lis_seed.sql

# 增量迁移脚本，必须按文件名顺序执行
for f in $(find lis-server/src/main/resources/db/migrations -name '*.sql' | sort); do
  mysql -uroot -p lisdata < "$f"
done
```

全新空库**不需要**执行 `local_factory_reset.sql`，那是给已有脏数据、需要清库重来的场景用的。

## 4. 启动服务

```bash
# 后端
cd lis-server
mvn spring-boot:run

# 前端（另开终端）
cd lis-web
npm install
npm run dev
```

访问 `http://localhost:3000`。后端接口前缀为 `http://localhost:8080/api`。

## 5. 数据库还原（已有库清空重来）

仅在需要把已有库恢复到干净状态时执行，**会清空业务数据且不可回滚**，务必先备份：

```bash
mysqldump -uroot -p lisdata > lisdata_backup.sql

mysql -uroot -p lisdata < lis-server/src/main/resources/db/local_factory_reset.sql
mysql -uroot -p lisdata < lis-server/src/main/resources/db/common_lis_seed.sql
for f in $(find lis-server/src/main/resources/db/migrations -name '*.sql' | sort); do
  mysql -uroot -p lisdata < "$f"
done
```

`local_factory_reset.sql` 会 TRUNCATE 约 35 张业务表（患者、申请单、样本、结果、日志、质控、项目组合等），并重置仪器启用状态；随后必须用 `common_lis_seed.sql` 重建字典。

## 6. 常见问题

- **启动报数据库连接失败**：检查 `application-local.yml` 中的数据库地址、端口、账号密码是否与实际情况一致，并确认 `lisdata` 库已创建。
- **启动后查不到表**：说明第 3 步初始化没做或没做完，重新按顺序执行。
- **端口冲突**：后端改 `application.yml` 的 `server.port`，前端改 `vite.config.js` 的 `server.port`（同时改代理 `VITE_API_TARGET`）。
- **前端请求 404 / 跨 origins**：确认后端 context-path 是 `/api`，前端 proxy target 指向 `http://localhost:8080`。
