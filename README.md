# 有没有过期 · IEWS

用微信小程序记录食品和日用品的生产日期、保质期、图片及存放位置，按剩余天数筛选物品，在到期前收到提醒。管理员可以在网页端管理用户、公告、第三方服务和备份。

[本地环境部署](#本地环境部署) · [生产环境部署](#生产环境部署) · [第三方服务配置](#第三方服务配置) · [验收与排错](#验收与排错)

## 项目组成

| 目录 | 技术与职责 |
| --- | --- |
| [miniprogram](miniprogram/) | 原生微信小程序。微信登录、手动或扫码录入、图片上传、搜索、临期筛选、消息和提醒设置 |
| [admin-web](admin-web/) | Vue 3、Vite 4、Pinia、Element Plus、ECharts。统计看板、用户与管理员管理、公告、API 配置、备份和操作日志 |
| [backend](backend/) | Java 21、Spring Boot 3.5.6、Spring Data JPA、JWT、BCrypt。提供 REST 接口、文件服务、到期检查和数据库备份 |
| [database/schema.sql](database/schema.sql) | MySQL 8 初始化脚本，创建 9 张表及 5 条未启用的空配置，不含账号、业务数据、密钥或删表语句 |
| [deploy](deploy/) | Linux 单机部署所需的 systemd 服务、环境变量和 Nginx 配置示例 |

**到期提醒如何触发**　后端根据生产日期和保质期计算到期日。每天 08:00，Spring 定时任务检查剩余天数是否恰好等于任一提醒阈值，默认提前 30 天和 7 天。用户已绑定邮箱且邮件发送成功后，系统写入通知记录。同一物品在相同剩余天数已有记录时跳过发送。小程序还提供手动检查接口。

**先跑通管理后台**　数据库和后端就绪后，管理员可用密码和图形验证码登录。微信登录需要自己的小程序 AppID 和 AppSecret。条码、AI 建议、邮件及短信按需开通，详见[配置表](#第三方服务配置)。

## 本地环境部署

以下按 Windows PowerShell 编写。安装 Git、JDK 21、MySQL 8.0 或 8.4、Node.js 22 或 24 和 npm。开发小程序另装微信开发者工具。项目已包含 Maven Wrapper，首次构建需要联网下载 Maven 3.9.11 和依赖。

### 1. 获取源码并检查环境

```powershell
git clone https://github.com/KangKing0119/IEWS.git
Set-Location IEWS
java -version
.\backend\mvnw.cmd -v
mysql --version
node -v
npm.cmd -v
```

已有源码时直接进入仓库根目录。检查 Maven 输出中的 Java 版本也为 21。如果电脑上有多个 JDK，先将当前终端的 `$env:JAVA_HOME` 指向 JDK 21 安装目录，再将 `"$env:JAVA_HOME\bin;"` 加到 `$env:Path` 开头。

### 2. 初始化独立开发库

在仓库根目录执行 `mysql --default-character-set=utf8mb4 -u root -p`，输入数据库管理员密码。在 MySQL 提示符中执行以下语句，先替换示例中的密码。所有建库步骤只对**空的新库**执行一次。已有同名库时请换库名，并同步修改 JDBC 地址和授权语句。

```sql
CREATE DATABASE iews CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE iews;
SOURCE database/schema.sql
CREATE USER 'iews'@'127.0.0.1' IDENTIFIED BY '<替换为本地数据库独立密码>';
GRANT SELECT, INSERT, UPDATE, DELETE, SHOW VIEW, TRIGGER, LOCK TABLES
  ON iews.* TO 'iews'@'127.0.0.1';
SHOW TABLES;
SELECT api_name, status FROM api_configs;
EXIT
```

应有 9 张表、5 条 `status=0` 的配置。后端使用 `ddl-auto: none`，启动不会自动建表。请保留 `SOURCE` 独占一行的写法，避免用 PowerShell 的文本管道导入中文 SQL。

### 3. 启动后端

在仓库根目录打开第一个 PowerShell 窗口。密码提示中输入上一步为 `iews` 创建的密码。以下命令仅为当前进程设置变量，用 Node.js 生成随机 JWT 签名密钥。

```powershell
Set-Location backend
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/iews?serverTimezone=Asia/Shanghai&characterEncoding=UTF-8'
$env:SPRING_DATASOURCE_USERNAME = 'iews'
$env:SPRING_DATASOURCE_PASSWORD = (Get-Credential -UserName iews -Message '输入本地 MySQL 密码').GetNetworkCredential().Password
$env:JWT_SECRET = node -e "process.stdout.write(require('node:crypto').randomBytes(32).toString('hex'))"
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173'
$env:FILE_UPLOAD_PATH = 'uploads'
.\mvnw.cmd spring-boot:run
```

每次重新生成 `JWT_SECRET` 都会使旧登录态失效。签名密钥至少需要 32 字节，开发和生产分别生成。项目不会自动读取根目录下的 `.env` 文件。使用 IDE 时将相同变量填入运行配置，工作目录选 `backend/`。

### 4. 启动管理后台并创建首位管理员

在仓库根目录打开第二个 PowerShell 窗口。

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/health/detailed | ConvertTo-Json
Set-Location admin-web
npm.cmd ci
npm.cmd run dev
```

检查 `status` 和 `components.database` 均为 `UP`，`components.environment` 为 `dev`。打开 [管理后台登录页](http://localhost:5173/login)，应看到图形验证码。Vite 将 `/api` 和 `/uploads` 转发至 `127.0.0.1:8080`。

1. 点击“注册管理员账号”，填写用户名、密码和图形验证码。新账号默认是 `normal_admin`。
2. 在新的终端运行 `mysql -u root -p iews`。确认这是刚初始化的开发库、没有现存的 root 管理员，再把下面的用户名替换成刚注册的用户名。

```sql
SELECT id, username, role FROM admins;
UPDATE admins SET role = 'root_admin'
WHERE username = '<刚注册的用户名>' AND role = 'normal_admin';
```

确认只更新了 1 行，重新登录后应能进入“API密钥管理”。角色包括普通管理员 `normal_admin`、高级管理员 `advanced_admin` 和最高权限管理员 `root_admin`。生产环境采用下文的离线初始化方式。

### 5. 接入微信小程序

首次从 Git 克隆后，在仓库根目录执行以下命令。已有本机配置时直接编辑现有文件，避免覆盖。

```powershell
Copy-Item miniprogram/project.config.example.json miniprogram/project.config.json
Copy-Item miniprogram/config.example.js miniprogram/config.js
```

1. 在 `project.config.json` 中把 `touristappid` 换成自己的 AppID。在后台按[第三方服务配置](#第三方服务配置)填写并启用 `wechat`，两处 AppID 必须相同。AppSecret 只存服务端。
2. 用微信开发者工具导入 `miniprogram/`，无需 npm 构建。模拟器使用 `config.js` 中的 `http://127.0.0.1:8080/api`，保留 `/api`，末尾不加斜杠。开发调试本地 HTTP 时仅在开发者工具本地设置中临时跳过合法域名校验。
3. 编译后检查微信登录、首页和新增物品。真机中的 `127.0.0.1` 指向手机，真机联调推荐使用下文的 HTTPS 测试域名和独立测试库。不要把整个开发后端映射到公网。

Linux 或 macOS 本地开发时，用 `export 变量名='值'` 设置相同的环境变量，密码可通过 `read -rs SPRING_DATASOURCE_PASSWORD; export SPRING_DATASOURCE_PASSWORD` 输入。分别在对应目录运行 `sh mvnw spring-boot:run`、`npm ci && npm run dev`。模板复制命令用 `cp`。

## 生产环境部署

示例使用 Ubuntu 24.04、systemd、同机 MySQL 8 和 Nginx。以下命令从服务器上的仓库根目录执行。建议先部署单个后端实例，验证码保存在进程内，定时任务也会随每个实例启动。

| 入口 | 路由与访问范围 |
| --- | --- |
| `https://admin.example.com` | 管理后台和同源 API，仅允许本机及指定管理 VPN 网段访问，关闭自助注册 |
| `https://api.example.com` | 小程序接口白名单及只读 `/uploads/`，不公开管理接口 |
| `127.0.0.1:8080` 和 `127.0.0.1:3306` | 仅供服务器本机使用，分别运行 Spring Boot 和 MySQL |

> **上线前请保留管理端访问限制。** 部分管理接口依赖客户端传入的 `Admin-Id`，服务端未统一校验管理员身份。API 配置响应还包含凭据字段。将管理端仅提供给可信运维人员，不要将后端端口或整段 `/api/` 直接暴露到公网。CORS 和前端路由守卫都不能代替服务端授权。

### 1. 准备服务器与构建环境

准备两个实际域名、对应 DNS 解析、有效的 HTTPS 证书和管理员接入的 VPN 网段。模板假设 Nginx 直接接收客户端连接。如果前面有负载均衡或 CDN，需在可信入口落实同等访问限制。

```bash
sudo apt-get update
sudo apt-get install -y git openjdk-21-jdk-headless mysql-server mysql-client \
  nginx apache2-utils fontconfig fonts-dejavu-core openssl
sudo systemctl enable --now mysql
git clone https://github.com/KangKing0119/IEWS.git
cd IEWS
java -version
/usr/bin/java -version
node -v
npm -v
```

私有仓库需要有读取权限的 Git 身份。上面的系统包不包含 Node.js，构建机另行准备 Node.js 22 或 24 和 npm。也可以在 CI 构建后只将 JAR、`admin-web/dist/`、`database/` 和 `deploy/` 传到服务器，保持下文的相对路径。运行服务器需要 `/usr/bin/java` 指向 Java 21。

### 2. 初始化生产数据库和首位管理员

为生产库单独生成密码。从仓库根目录执行 `sudo mysql --default-character-set=utf8mb4`，若数据库使用密码认证则用 `mysql --default-character-set=utf8mb4 -u root -p`。只在新库执行以下初始化。

```sql
CREATE DATABASE iews CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE iews;
SOURCE database/schema.sql
CREATE USER 'iews'@'127.0.0.1' IDENTIFIED BY '<替换为生产数据库独立密码>';
GRANT SELECT, INSERT, UPDATE, DELETE, SHOW VIEW, TRIGGER, LOCK TABLES
  ON iews.* TO 'iews'@'127.0.0.1';
SHOW TABLES;
SELECT COUNT(*) FROM admins;
EXIT
```

确认管理员数量为 0。在服务器终端执行下列命令，按提示输入两次新的管理员密码。`iewsadmin` 是示例用户名，可以自行替换。

```bash
htpasswd -nBC 12 iewsadmin
```

复制输出中冒号之后完整的 BCrypt 哈希，保留开头的 `$` 及所有后续字符。进入 `sudo mysql iews`，将下面的占位符替换为哈希。请在 MySQL 交互窗口执行，避免 Shell 展开 `$`。

```sql
INSERT INTO admins (username, password, role, status)
VALUES ('iewsadmin', '<替换为完整 BCrypt 哈希>', 'root_admin', 1);
SELECT username, role, status FROM admins;
EXIT
```

### 3. 构建并安装后端和管理后台

```bash
(cd backend && sh mvnw clean package)
(cd admin-web && npm ci && npm run build)
test -s backend/target/backend-0.0.1-SNAPSHOT.jar
test -s admin-web/dist/index.html
```

确认两项构建都成功后再安装。首次部署时创建专用系统账号。

```bash
sudo useradd --system --user-group --home-dir /var/lib/iews --shell /usr/sbin/nologin iews
sudo install -d -m 0755 /opt/iews /var/www/iews
sudo install -m 0644 backend/target/backend-0.0.1-SNAPSHOT.jar /opt/iews/backend.jar
sudo cp -R admin-web/dist/. /var/www/iews/
sudo install -d -m 0700 /etc/iews
sudo install -m 0600 -o root -g root deploy/iews.env.example /etc/iews/iews.env
openssl rand -hex 32
sudoedit /etc/iews/iews.env
```

按 [iews.env.example](deploy/iews.env.example) 填写以下配置。**升级时保留已有环境文件**，重新复制空模板会覆盖运行中的配置。

| 变量 | 填写方法 |
| --- | --- |
| `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` | 核对库名、库账号，填入第 2 步的应用数据库密码 |
| `JWT_SECRET` | 粘贴上一步生成的 64 位十六进制随机字符串。不要把生成命令写进环境文件。重启应沿用相同值 |
| `JWT_EXPIRATION` | 毫秒，默认 `86400000`，即 24 小时 |
| `CORS_ALLOWED_ORIGINS` | 管理端的完整来源，如 `https://admin.example.com`，不含路径或尾斜杠。多个来源用英文逗号分隔 |
| `SPRING_PROFILES_ACTIVE`、`SERVER_ADDRESS`、`SERVER_PORT` | 分别保持 `prod`、`127.0.0.1` 和 `8080` |
| `FILE_UPLOAD_PATH` | 生产使用可持久化的绝对路径，模板使用 `/var/lib/iews/uploads` |

### 4. 通过 systemd 启动后端

```bash
sudo install -m 0644 deploy/iews.service /etc/systemd/system/iews.service
sudo systemd-analyze verify /etc/systemd/system/iews.service
sudo systemctl daemon-reload
sudo systemctl enable --now iews
sudo systemctl status iews --no-pager
curl -fsS http://127.0.0.1:8080/api/health/detailed
```

[服务文件](deploy/iews.service) 使用上海时区，自动创建工作目录 `/var/lib/iews`。首次启动需等待应用初始化。确认返回结果包含 `"database":"UP"`、`"environment":"prod"` 和 `"status":"UP"`。启动失败用 `sudo journalctl -u iews -n 100 --no-pager` 查看原因。修改环境文件后运行 `sudo systemctl restart iews`。

### 5. 配置 Nginx 和 HTTPS

```bash
sudo install -m 0644 deploy/nginx.conf /etc/nginx/conf.d/iews.conf
sudoedit /etc/nginx/conf.d/iews.conf
```

编辑 [Nginx 模板](deploy/nginx.conf) 时完成以下替换。

- 将所有 `admin.example.com` 和 `api.example.com` 改成对应域名，包括 `server_name`、主机判断与证书路径。证书和私钥需预先就位。
- 将 `192.0.2.0/24` 换成可信管理员 VPN 的实际来源网段，保留 `deny all`。不要将应用端口和 MySQL 端口对公网开放。
- 核对管理端静态目录内直接有 `index.html`。保留 `try_files` 回退和代理前缀，以便刷新 Vue 路由、请求 API 和访问图片。

```bash
sudo nginx -t && sudo systemctl enable --now nginx && sudo systemctl reload nginx
curl -s -o /dev/null -w '%{http_code}\n' https://api.example.com/api/admin/captcha
```

替换命令中的域名。公网 API 对管理路径应返回 `404`。从受信网络打开管理域名的 `/login`，用首位管理员账号登录，刷新 `/dashboard` 仍应显示页面。确认 VPN 之外无法访问管理后台。

### 6. 配置并发布小程序

1. 先在受限管理后台设置生产用的 `wechat` 及所需第三方服务。小程序使用[本地部署第 5 步](#5-接入微信小程序)的两个模板生成配置，替换为正式 AppID。
2. 将 `miniprogram/config.js` 的 `baseUrl` 改成 `https://api.example.com/api`，按实际情况填写 `icp`。不要在小程序包中写入 AppSecret、数据库密码或服务端密钥。
3. 在微信公众平台配置 `request`、`uploadFile`、`downloadFile` 所需的合法域名，例如 `https://api.example.com`，这里只填域名，不带 `/api`。恢复开发者工具的域名校验，核对隐私说明和相机等权限用途。
4. 以体验版在真机验证登录、图片上传与回显、物品录入、搜索、设置及消息，再通过微信开发者工具上传代码，在公众平台提交审核，通过后发布。

### 7. 维护和回滚

- **备份**　每天 02:00 调用 `mysqldump`，保留 7 天。用管理后台手动执行一次备份，检查 `/var/lib/iews/backups/` 下的 SQL，再在隔离空库做恢复演练。若报表空间权限错误，检查当前 MySQL 客户端的 `--no-tablespaces` 选项和备份权限。图片在 `uploads/`，需单独备份。
- **数据保护**　日志、上传目录和备份都位于 `/var/lib/iews/` 下。备份可能包含第三方密钥，日志可能包含联系方式，限制读取权限并将备份加密后异地保存。`/uploads/` 下的图片可通过链接访问，不适合存储私密资料。
- **升级**　先备份数据库、上传文件和上一版 JAR、静态目录。用同一提交构建后替换两端产物，重启 `iews` 并复查健康状态。升级不要重复导入初始化脚本。回滚时恢复上一版 JAR 和静态目录，若表结构有变更需先确认数据库兼容性。

## 第三方服务配置

管理后台的“API密钥管理”可编辑和启用现有记录。初始化脚本预置了下列 5 个名称，字段为空，状态为禁用。按需点击“编辑”，保存后打开对应开关。

| `api_name` | API 密钥 `api_key` | API 地址 `base_url` | 描述 `description` |
| --- | --- | --- | --- |
| `wechat` | 微信小程序 AppID | 小程序 AppSecret | 可留空 |
| `barcode` | 条码查询 APPCODE | 服务商主机地址，代码追加 `/bar-code/query` | 可留空 |
| `deepseek` | API Key | 接口根地址，代码追加 `/chat/completions` | 可留空。未启用时使用默认储存建议 |
| `aliyun_directmail` | AccessKey ID | AccessKey Secret | 已验证的发件人邮箱 |
| `aliyun_sms` | AccessKey ID | AccessKey Secret | 依次填签名、登录注册模板、旧号验证模板、重置密码模板、新号验证模板，使用英文逗号分隔 |

`base_url` 在微信、邮件和短信记录中存放密钥，管理页面会显示这个字段。不要分享截图、数据库导出或包含真实配置的日志。邮件与短信客户端会缓存配置，轮换凭据后重启后端并用测试账号复验。

## 验收与排错

| 检查项 | 预期结果及排查方法 |
| --- | --- |
| 服务状态 | `GET /api/health` 仅反映进程状态。服务器本机访问 `GET /api/health/detailed` 并检查 JSON 内的 `components.database`，数据库异常时也可能返回 HTTP 200 |
| 后端启动 | 确认 Java 21、数据库可连接、9 张表齐全、环境变量已传入。服务文件会拒绝空数据库密码和过短的 JWT 密钥 |
| 管理端登录 | `GET /api/admin/captcha` 应返回图片和验证码标识。图片缺失时检查反向代理及系统字体。只有已授权网络才可访问生产管理域名 |
| 小程序登录 | 核对 `wechat` 的启用状态、AppID、AppSecret、合法域名以及后端能否访问微信接口。切换环境后清理旧登录缓存 |
| 图片上传 | 上传一张小于 5 MB 的图片，确认 `POST /api/upload/image` 返回的 `/uploads/` 路径可以回显。失败时核对写权限、域名和代理大小限制 |
| 到期提醒 | 用测试物品设置到期日和提醒阈值，核对上海时区、邮箱绑定、邮件服务和 `notification` 表。同一天数已有通知或错过触发日时不会补发 |
| 部署变更 | 新增小程序接口时同步检查 `deploy/nginx.conf` 的方法和路径白名单。更新后先执行 `nginx -t`，通过后再重载 |

仓库只提供初始化结构和示例配置。提交前检查 `git diff --cached --name-only`，确保没有本机配置、证书私钥、真实数据、运行日志和备份。
