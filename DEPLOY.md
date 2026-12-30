# 部署说明（DEPLOY）

| 项目 | 内容 |
| --- | --- |
| 应用 | 学生成绩管理系统（`score-management.war`） |
| 文档版本 | v1.1（2026-12-28，第一轮反馈修订） |
| 技术基线 | Java EE 8（`javax.servlet.*`）+ Tomcat 9 + MySQL 8 + Maven 3.8+ |

本项目是 JSP/Servlet/JDBC 课程项目，打包成 `score-management.war`，部署在外置 **Tomcat 9** 上。本文档覆盖环境准备、数据库初始化、连接配置、Tomcat 部署步骤、部署后验证和常见启动错误处理，按顺序执行即可在他人机器上复现。

## 1. 环境要求

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 8 / 11 / 17+ 均可 | 编译目标为 Java 11（`maven.compiler.release=11`）；本机测试用 JDK 24.0.2 编译、Tomcat 9 运行 |
| Tomcat | **9.0.x** | 必须 Tomcat 9：项目使用 `javax.servlet.*`；Tomcat 10+ 已改成 `jakarta.servlet.*`，不能直接使用 |
| MySQL | 8.0+ | 库名 `score_db`，字符集 utf8mb4；本机测试用 8.4.10 |
| Maven | 3.8+ | 也可以用 IDEA 自带的 Maven；本机测试用 3.9.16 |
| 浏览器 | 现代浏览器 | 用 Chrome / Edge 访问；需支持 JSTL 页面渲染 |

> 本机部署路径（可按实际环境修改）：Tomcat `D:\apache-tomcat-9.0.122`、JDK `D:\java\jdk-24.0.2`、Maven `D:\apache-maven-3.9.16`。

## 2. 获取代码并确认目录

```powershell
git clone https://github.com/2683434951-prog/javaee-cd-2026-24110741068-luojisen.git
cd javaee-cd-2026-24110741068-luojisen
```

项目根目录应包含：`pom.xml`、`src/`、`db/`、`docs/`、`tools/`、`deploy.bat`、`README.md`、`DEPLOY.md`。

## 3. 配置数据库连接

连接信息不写在代码里，也没有提交到仓库。先复制模板再填写本机账号密码：

```powershell
Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
# 编辑 src\main\resources\db.properties：
#   db.username=你的 MySQL 账号（例如 root）
#   db.password=你的 MySQL 密码
```

`db.properties` 已加入 `.gitignore`，不会被提交；仓库里只存在 `db.properties.example`。模板内容：

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/score_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&useUnicode=true&allowPublicKeyRetrieval=true
db.username=root
db.password=你的密码
```

## 4. 初始化数据库

数据库名 `score_db`，共 3 张表：`student`（学生）、`user`（登录账号，密码存 MD5 摘要）、`score`（成绩）。执行顺序必须是先结构后数据：

```powershell
# 方式一：用 MySQL 客户端（Navicat / IDEA 数据库面板 / mysql 命令行）
mysql -uroot -p < db/01_schema.sql
mysql -uroot -p < db/02_data.sql

# 方式二：本机 mysql 客户端不可用（本机缺 OpenSSL DLL）时，用仓库里的 JDBC 小工具
java -cp C:\Users\26834\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar tools/InitDb.java
```

`InitDb.java` 不带参数时默认依次执行 `db/01_schema.sql`、`db/02_data.sql`，连接信息读取 `src/main/resources/db.properties`。成功后控制台输出：

```text
executed db\01_schema.sql
executed db\02_data.sql
schema executed OK
students=6 users=2 scores=10 javaAvg=70.0
```

**初始测试数据与账号**（见 `db/02_data.sql`）：

| 账号 | 密码（明文） | 角色 | 说明 |
| --- | --- | --- | --- |
| teacher | 123456 | 教师 | 可录入成绩、查看统计 |
| 2024001 | 123456 | 学生（张三） | 可查看本人成绩 |

- `user.password` 保存明文密码的 MD5 摘要（123456 → `e10adc3949ba59abbe56e057f20f883e`），登录时由 `PasswordUtil.md5` 转换后比对。
- 初始数据：6 个学生（2024001–2024006）、10 条成绩（Java程序设计 5 条、数据库原理 5 条）。
- 注意：`db/01_schema.sql` 含 `DROP TABLE`，重复执行会清空已有数据，仅用于初始化/演示环境。
- MySQL 客户端字符集建议 `--default-character-set=utf8mb4`，避免中文课程名导入乱码。

## 5. 构建

```powershell
mvn clean package
# 产物：target/score-management.war
```

编译目标 Java 11；Tomcat 使用 JDK 8/11/17/21/24 均可运行。若 Maven 第一次运行下载依赖较慢，可检查 Maven `settings.xml` 的镜像配置。

## 6. 部署到 Tomcat 9

### 6.1 手动步骤

```powershell
# 1. 停止已有 Tomcat（Windows 示例，路径按本机修改）
D:\apache-tomcat-9.0.122\bin\shutdown.bat

# 2. 备份旧部署（可选）
Move-Item D:\apache-tomcat-9.0.122\webapps\score-management.war D:\apache-tomcat-9.0.122\webapps\score-management.war.bak -Force -ErrorAction SilentlyContinue

# 3. 删除旧的解压目录，避免旧 JSP/class 缓存
Remove-Item D:\apache-tomcat-9.0.122\webapps\score-management -Recurse -Force -ErrorAction SilentlyContinue

# 4. 复制新 WAR
Copy-Item target\score-management.war D:\apache-tomcat-9.0.122\webapps\ -Force

# 5. 启动 Tomcat
D:\apache-tomcat-9.0.122\bin\startup.bat
```

WAR 文件名决定上下文路径，必须保持 `score-management.war`，部署后访问：
`http://localhost:8080/score-management/`

### 6.2 一键脚本（本机）

仓库根目录提供：

| 脚本 | 作用 |
| --- | --- |
| `deploy.bat` | 停止 Tomcat → Maven 打包 → 清理旧部署 → 复制 WAR → 启动 Tomcat |
| `start-server.bat` | 启动 Tomcat（已在运行会提示，不会重复启动） |
| `stop-server.bat` | 停止 Tomcat |

脚本中的路径按本机环境写死，换机器时请先修改脚本里的 `JAVA_HOME`、`CATALINA_HOME`、`MAVEN_HOME`，或直接使用 6.1 的手动步骤。

### 6.3 在 IDEA 中运行（可选）

1. `File → Open` 打开项目根目录（含 `pom.xml`），按 Maven 项目导入。
2. `Project Structure → Project SDK` 选择 JDK 8/11（或本机 JDK，Language level 11）。
3. `Run → Edit Configurations → + → Tomcat Server → Local`：
   - Application server 选择 Tomcat 9 安装目录；
   - Deployment 添加 `score-management:war exploded`，Application context 填 `/score-management`。
4. 启动后访问 `http://localhost:8080/score-management/`。

## 7. 部署后验证

| 检查项 | 地址 / 命令 | 期望结果 |
| --- | --- | --- |
| 应用存活 | `GET /score-management/health` | `status=UP,db=UP,version=1.0` |
| 数据库与 DAO | `GET /score-management/test` | 打印 2024001 的成绩及平均分、及格率 |
| 首页 | `GET /score-management/` | HTTP 200，中文正常 |
| 教师登录 | `teacher / 123456` | 302 跳转 `/teacher/index.jsp` |
| 学生登录 | `2024001 / 123456` | 302 跳转 `/student/index.jsp` |
| 课程统计 | 统计 `Java程序设计` | 平均 70.0、及格率 60.0%（5 人，及格 3 人） |
| 业务规则 | 录入分数 120 | 提示“分数必须在 0 到 100 之间” |
| 学生成绩 | 学生 2024001 查看 | 85、78，个人平均 81.5 |

`/health` 只有在数据库连接正常时才返回 `db=UP`，避免“页面打开但数据库没连上”被误判成部署成功。验证完成后可删除开发自检接口 `/test` 或限制其访问。

## 8. 常见启动错误及解决方法

| 现象 | 可能原因 | 解决方法 |
| --- | --- | --- |
| 访问 `/score-management/` 404 | WAR 没复制进 `webapps`；文件名不是 `score-management.war`；上下文路径不对 | 确认 `webapps\score-management.war` 存在；必须访问 `/score-management/` 而不是根路径；等待 Tomcat 解压完成（查看 `logs/catalina.*.log`） |
| 启动日志 `ClassNotFoundException: javax.servlet.*` 或页面 500 | 使用了 Tomcat 10/11（包名为 `jakarta.servlet.*`） | 换用 Tomcat 9.0.x；检查 pom 中依赖是 `javax.servlet-api 4.0.1`，代码无 `jakarta.*` |
| 500，`数据库配置加载失败` / `类路径下找不到 db.properties` | 没复制 `db.properties` 或没有重新打包 | 复制 `src\main\resources\db.properties.example` 为 `db.properties` 并填写；执行 `mvn clean package` 后重新部署 |
| `Access denied for user 'root'@'localhost'` | `db.properties` 中账号或密码错误 | 用 MySQL 客户端验证账号密码；修改 `db.properties` 后重新打包部署 |
| `Unknown database 'score_db'` | 未执行建库脚本 | 按第 4 节执行 `db/01_schema.sql`、`db/02_data.sql` |
| `Communications link failure` / 连接超时 | MySQL 服务未启动或端口不是 3306 | 启动 MySQL 服务（本机服务名 `MySQL84`）；检查 `db.url` 的 host/port |
| 页面中文乱码 | JSP/请求/JDBC 编码链不一致 | 确认 JSP `pageEncoding="UTF-8"`、`EncodingFilter` 已注册、JDBC URL 带 `characterEncoding=utf8`，并且 `EncodingFilter` 先于 LoginFilter |
| 端口 8080 被占用 | 已有 Tomcat 或其他程序监听 8080 | 先运行 `stop-server.bat`；或修改 `conf/server.xml` 的 Connector 端口，并同步修改访问地址 |
| 修改代码后页面不变 | Tomcat 仍在使用旧的解压目录/JSP 编译缓存 | 停止 Tomcat，删除 `webapps/score-management` 后重新复制 WAR；必要时清理 `work/Catalina/localhost/score-management` |
| `javac 非法字符: '\ufeff'`（自己编译时） | 源文件保存为带 BOM 的 UTF-8 | 将 Java 源文件保存为无 BOM UTF-8；本项目 pom 已设置 UTF-8 |
| `mysql` 命令无法启动（本机） | 本机 mysql 客户端缺少 OpenSSL DLL，报 `0xC0000135` | 使用 `tools/InitDb.java` 通过 JDBC 执行脚本（见第 4 节方式二），或安装可用 MySQL 客户端 |

更多数据库/业务规则说明见：`docs/设计/数据库设计说明书.md`、`docs/需求/需求规格说明书.md`。

## 9. 重置测试数据

```powershell
# 会重建三张表并恢复 6 个学生 / 2 个账号 / 10 条成绩
java -cp <mysql-connector-j.jar> tools/InitDb.java
```

或在 MySQL 客户端依次重新执行 `db/01_schema.sql`、`db/02_data.sql`。

## 10. 生产环境与连接池注意事项

本项目为课程演示，使用 `DriverManager` 每次获取连接，未引入连接池（保持课程范围）。如部署到生产环境，建议：

1. **使用连接池**：在 Tomcat 的 `context.xml` 中配置 `Resource`（Tomcat JDBC Pool / DBCP），设置 `maxTotal`、`maxIdle`、`maxWait`、连接校验与泄漏回收参数，代码通过 `DataSource` 获取连接，避免每次请求新建物理连接。
2. **使用最小权限数据库账号**：不要用 `root`；为应用创建只对 `score_db` 有 `SELECT/INSERT/UPDATE/DELETE` 权限的账号，密码不要写进代码或仓库；本机可用 `db.properties`，服务器建议环境变量或密钥管理。
3. **连接安全**：生产环境启用数据库 TLS（`useSSL=true` 并配置可信证书），MySQL 端口只对本机/内网开放；限制 Tomcat 管理端口访问来源。
4. **弱密码与认证**：测试账号 `123456` 只能用于课程演示，公网部署前必须修改；登录失败次数限制、验证码、CSRF 防护、会话固定防护等按实际部署要求补充，不能直接照搬演示配置。
5. **减少信息暴露**：生产关闭 `/test` 自检接口或加访问限制；Tomcat 错误页关闭详细堆栈；`/health` 会访问数据库，监控频率不宜过高，避免把数据库连接打满。
6. **备份与迁移**：定期备份 `score_db`；`db/01_schema.sql` 含 `DROP TABLE`，生产环境禁止直接执行；结构变更应使用增量 SQL 并在测试环境验证。
7. **部署前检查**：确认 `javax.servlet.*` 与 Tomcat 9 匹配、数据库配置未被提交、日志目录可写、8080/管理端口未被公网暴露。
