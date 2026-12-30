# Java EE 课程设计 · 学生成绩管理系统

**题目：** 学生成绩管理系统（JavaEE 实验四个人选题）  
**抽题编号：** 待按问卷星/平台个人抽题记录补录（与《需求规格说明书》一致；需本人提供实际记录后补录）  
**学生：** 罗集森（24110741068，24 软工 2 班）  
**课程：** Java EE 及高级开发课程设计（2026 春，2 班）

## 一、项目简介

面向课程场景的成绩管理系统：教师登录后按“学号 + 课程 + 分数”录入成绩、查看课程平均分与及格率；学生登录后查看本人各科成绩与个人平均分。系统按 Java EE 8 课程基线实现：JSP + JSTL/EL 负责展示，Servlet 负责控制与校验，Filter 负责编码和登录/角色拦截，DAO + JDBC 访问 MySQL，Session 保存登录状态。

## 二、技术栈

| 层 | 技术 | 版本/说明 |
| --- | --- | --- |
| 容器 | Apache Tomcat | 9.0.x（必须 9，使用 `javax.servlet.*`） |
| Web | Servlet / JSP / JSTL | Servlet 4.0、JSP 2.3、JSTL 1.2（javax） |
| 数据访问 | 原生 JDBC | `PreparedStatement`，无 ORM |
| 数据库 | MySQL | 8.0+（本机 8.4.10），库 `score_db` |
| 构建 | Maven | 3.8+（本机 3.9.16），编译目标 Java 11 |
| JDK | JDK | 8/11 可运行；本机用 JDK 24 编译（`maven.compiler.release=11`） |
| 前端 | JSP + CSS | 无前端框架 |

> 兼容性说明：项目不使用 Spring Boot、MyBatis、Jakarta EE 9+ / Tomcat 10+，pom 依赖为 `javax.servlet-api 4.0.1`、`javax.servlet.jsp-api 2.3.3`、`jstl 1.2`、`mysql-connector-j 8.4.0`。

## 三、功能

| 角色 | 功能 |
| --- | --- |
| 教师 | 登录、录入成绩（学号 + 课程 + 分数；分数 0-100、学号存在性、重复录入校验）、按课程查看平均分/及格率/参考人数/及格人数，成绩明细表支持点击表头按学号/姓名/分数排序 |
| 学生 | 登录、分页查看本人各科成绩、是否及格、个人平均分（非法页码按第 1 页处理） |
| 公共 | 未登录拦截、角色越权拦截、退出登录、UTF-8 编码统一、`/health` 健康检查 |

## 四、目录说明


    .
    ├── README.md                      本文件
    ├── DEPLOY.md                      部署说明与故障排查
    ├── AI_LOG.md                      AI 协作记录
    ├── pom.xml                        Maven 配置
    ├── deploy.bat / start-server.bat / stop-server.bat   本机一键部署/启停脚本
    ├── db/
    │   ├── 01_schema.sql              建库建表（含主键、外键、唯一索引、课程索引）
    │   └── 02_data.sql                初始化数据（6 名学生、2 个账号、10 条成绩）
    ├── docs/
    │   ├── 需求/需求规格说明书.md
    │   ├── 设计/架构设计说明书.md
    │   ├── 设计/数据库设计说明书.md
    │   ├── 设计/接口清单.md
    │   ├── 测试/测试用例集.md
    │   ├── 测试/测试报告.md
    │   ├── 测试/缺陷登记与回归记录.md
    │   └── screenshots/               界面截图
    ├── src/main/java/com/example/score/
    │   ├── util/DBUtil.java           加载驱动、读取 db.properties、连接、关闭资源
    │   ├── util/PasswordUtil.java     密码 MD5 摘要
    │   ├── entity/User.java           用户实体
    │   ├── entity/Score.java          成绩实体
    │   ├── dao/UserDao.java           登录查询（按用户名 + 密码摘要）
    │   ├── dao/StudentDao.java        学号是否存在、查姓名
    │   ├── dao/ScoreDao.java          录入、按学号查、平均分、及格率、人数
    │   ├── servlet/LoginServlet.java  /login
    │   ├── servlet/LogoutServlet.java /logout
    │   ├── servlet/ScoreServlet.java  /score（action=list/stats/add）
    │   ├── servlet/HealthServlet.java /health
    │   ├── servlet/TestServlet.java   /test（开发自检）
    │   └── filter/EncodingFilter.java、LoginFilter.java
    ├── src/main/webapp/               JSP 页面、CSS、web.xml
    ├── src/main/resources/db.properties.example   数据库配置模板
    ├── tools/InitDb.java              用 JDBC 执行 db 脚本的小工具
    └── 实验报告/                      实验一至实验八报告（JavaEE 实验）


## 五、数据库初始化

1. 复制配置模板并填写本机 MySQL 账号密码（`db.properties` 已被 `.gitignore` 排除）：

```powershell
Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
# 编辑 src\main\resources\db.properties 的 db.username / db.password
```

2. 执行建库与初始化数据脚本（任选一种）：

```powershell
# 方式一：mysql 客户端
mysql -u root -p < db/01_schema.sql
mysql -u root -p < db/02_data.sql

# 方式二：本机 mysql 客户端不可用（缺 DLL）时用工具，默认依次执行 db 下两个脚本
java -cp <mysql-connector-j-8.4.0.jar> tools/InitDb.java
```

脚本会创建 `score_db`、`student`、`user`、`score`，并写入 6 个学生、2 个账号、10 条成绩；重复执行会重建表结构（`01_schema.sql` 含 DROP TABLE，仅用于初始化/演示）。

初始测试账号（详见 `db/02_data.sql` 注释与第七节）：教师 `teacher / 123456`；学生 `2024001 / 123456`（张三）。

## 六、本地运行

### 1. IDEA

1. `File → Open` 打开本目录（含 `pom.xml`），按 Maven 项目导入。
2. Project SDK 选 JDK 8/11（或本机 24，Language level 11）。
3. `Run → Edit Configurations → + → Tomcat Server → Local`：Application server 选 Tomcat 9；Deployment 添加 `score-management:war exploded`，Application context 填 `/score-management`。
4. 启动后访问 `http://localhost:8080/score-management/`。

### 2. 命令行

```powershell
mvn clean package
Copy-Item target\score-management.war <Tomcat9>\webapps\ -Force
<Tomcat9>\bin\startup.bat
```

本机可用 `deploy.bat` 一键完成“打包 → 清理旧部署 → 复制 WAR → 启动”。详见 [`DEPLOY.md`](DEPLOY.md)。

### 3. 部署验证

| 检查项 | 地址 | 期望 |
| --- | --- | --- |
| 健康检查 | `GET /score-management/health` | `status=UP,db=UP,version=1.0` |
| 首页 | `GET /score-management/` | 200，中文正常 |
| 教师入口 | `teacher / 123456` | 跳转教师首页，可录入与统计 |
| 学生入口 | `2024001 / 123456` | 跳转学生首页，查看本人成绩 |
| 统计手算 | Java程序设计 | 平均 70.0、及格率 60.0%（5 人，及格 3 人） |

## 七、测试账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| teacher | 123456 | 教师 |
| 2024001 | 123456 | 学生（张三） |

> `user.password` 中保存的是密码的 MD5 摘要（123456 → `e10adc3949ba59abbe56e057f20f883e`），登录时由 `PasswordUtil.md5` 转换后比对，不存明文。

## 八、文档索引

- 需求：[docs/需求/需求规格说明书.md](docs/需求/需求规格说明书.md)
- 架构设计：[docs/设计/架构设计说明书.md](docs/设计/架构设计说明书.md)
- 数据库设计：[docs/设计/数据库设计说明书.md](docs/设计/数据库设计说明书.md)
- 接口清单：[docs/设计/接口清单.md](docs/设计/接口清单.md)
- 测试用例集：[docs/测试/测试用例集.md](docs/测试/测试用例集.md)
- 测试报告：[docs/测试/测试报告.md](docs/测试/测试报告.md)
- 缺陷登记与回归：[docs/测试/缺陷登记与回归记录.md](docs/测试/缺陷登记与回归记录.md)
- 部署说明：[DEPLOY.md](DEPLOY.md)
- AI 协作日志：[AI_LOG.md](AI_LOG.md)
- 界面截图：[docs/screenshots/](docs/screenshots/)

## 九、关键设计说明（答辩可讲）

1. `ScoreDao.getPassRate` 用一条 SQL 同时取总数和及格数：`SUM(CASE WHEN score >= 60 THEN 1 ELSE 0 END)`，总数为 0 时返回 0，避免除零；及格率按百分数返回（60.0 表示 60%）。
2. `getAvg` 用 `rs.wasNull()` 区分“没有记录”和“平均分真的是 0”。
3. 重复录入先用 `SELECT COUNT(*)` 判断，并以数据库唯一索引 `uk_student_course(student_no, course_name)` 兜底。
4. 分数校验在服务端完成（0 ≤ score ≤ 100），不依赖前端。
5. 登录与角色由 `LoginFilter` 统一拦截；密码由 `UserDao` 转 MD5 摘要后查询。

## 十、AI 工具使用声明

本项目在开发过程中使用 **DeepSeek Harness（AI 编码助手，deepseek-flash 模型）** 辅助完成代码骨架、SQL、部署脚本与文档草稿，使用情况逐条记录在 [`AI_LOG.md`](AI_LOG.md)。所有 AI 产出均在本机经编译、部署、功能测试/回归验证后提交；统计结果经手算核对。未使用 Spring Boot、MyBatis 等课程范围外框架，未使用 Tomcat 10 / Jakarta EE 包名。

## 十一、已知限制

1. 学生注册、成绩修改/删除、批量导入导出、分页暂未实现。
2. 密码使用 MD5 摘要（未加盐），生产环境应升级为加盐哈希。
3. 无自动化单元测试，当前以手工/HTTP 功能测试与回归记录为主。
4. 部署脚本中的 JDK、Tomcat、Maven 路径为本机路径，换机器需按 `DEPLOY.md` 调整或手动执行命令。
5. 本仓库由原有“javaee-homework”迁移而来（原仓库保留）；课程设计按 `javaee-cd-年份-学号-姓名拼音` 规范命名。
