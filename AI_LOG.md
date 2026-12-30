# AI 协作日志（AI_LOG）

| 项目 | 内容 |
| --- | --- |
| 项目 | 学生成绩管理系统（Java EE 课程设计） |
| 学生 | 罗集森（24110741068，24 软工 2 班） |
| 使用的 AI 工具 | DeepSeek Harness（AI 编码助手，deepseek-flash 模型） |
| 说明 | 以下记录开发过程中的实质性 AI 协作；每条均在本机实际编译、部署或运行验证后决定采纳/修改 |

## 记录清单

| 编号 | 日期 | 目的 | 提示要点（摘要） | AI 产出摘要 | 采纳与人工修改 | 验证结果 |
| --- | --- | --- | --- | --- | --- | --- |
| AI-01 | 2026-11-04 | 环境确认与项目骨架 | 列出 JSP/Servlet + MySQL 成绩管理课程项目所需 JDK/Tomcat/MySQL/Maven/IDEA 版本及 Maven Web 项目配置 | 环境清单、pom.xml、web.xml、index.jsp、建库脚本 | 采纳环境清单（JDK 24.0.2、Tomcat 9.0.122、MySQL 8.4.10、Maven 3.9.16）；确认必须使用 Tomcat 9 与 `javax.servlet.*`；本机 mysql 客户端缺 DLL，改为 JDBC 执行脚本 | 部署 index.jsp 访问 200，中文正常 |
| AI-02 | 2026-11-04 | 数据层骨架 | 按 user/student/score 三表写 DBUtil（加载驱动、取连接、关闭资源）、Score 实体、ScoreDao（addScore/getByStudentNo/getAvg/getPassRate） | DBUtil.java、Score.java、ScoreDao.java、TestServlet | 采纳；DBUtil 连接参数先写死，后续（AI-05）外置为 db.properties；修复 PowerShell 写入 UTF-8 BOM 导致 javac 报非法字符 | TestServlet 输出 2024001 两条成绩，Java 平均 70.0、及格率 60.0% |
| AI-03 | 2026-11-04 | 登录与角色拦截 | 写 LoginServlet：查 user 表，role/student_no 存 Session，教师/学生跳不同首页；失败 forward login.jsp；再加未登录拦截 | LoginServlet.java、LogoutServlet.java、UserDao.java、StudentDao.java、LoginFilter.java、EncodingFilter.java、web.xml | 采纳；**按“不超过课程范围”修改**：去掉 `session.invalidate()` 重建 Session 的会话固定防护写法，改为直接 `req.getSession()`；去掉 `SQLIntegrityConstraintViolationException` 特定异常捕获 | 教师/学生登录跳转正确；未登录访问被 302 到登录页；越权访问被拦截 |
| AI-04 | 2026-11-04 | 录入、查询与统计页面 | addScore.jsp 表单校验 0-100、学号存在；ScoreServlet action=list/stats；myScores.jsp 用 JSTL c:forEach 渲染；stats.jsp 展示平均分/及格率 | ScoreServlet.java、addScore.jsp、stats.jsp、myScores.jsp、score-management 样式 | 采纳；**修改**：重复录入判断改为先 `SELECT COUNT(*)` 再插入（数据库唯一索引兜底）；页面回显输入使用 `<c:out>`；`fmt:formatNumber` 验证在本机不生效，改为实体 `getScoreText()` | 24 条功能用例（TC01–TC24）通过；手算 Java 平均 70.0/及格率 60.0% 与页面一致 |
| AI-05 | 2026-11-04 | 一键部署与 Git 提交 | 提供 deploy.bat/start-server.bat/stop-server.bat、README、TEST-REPORT，并准备公开 GitHub 仓库 | 三个 bat 脚本、README.md、TEST-REPORT.md、部署说明 | 采纳；执行 deploy.bat 完成打包—清理—复制 war—启动；将数据库密码从 DBUtil 移入 `db.properties` 并加入 .gitignore，重写历史确保不泄露密码 | 一键部署访问 200；统计 70.0/60.0%；公开仓库无 db.properties 与密码 |
| AI-06 | 2026-12-08 | 实验六至八：部署搭档项目 | 按搭档仓库 interactive_game（javaee 目录、魔识项目）的 DEPLOY.md 部署，并重写实验六/七/八报告 | 部署步骤、报告三份 docx；为本人项目补 `/health` 健康检查与 DEPLOY.md | 采纳部署与报告；搭档代码只读 clone，未修改；本人项目新增 `HealthServlet` 与 DEPLOY.md；对本机缺 docker、JDK 版本差异等按实际情况记录 | 搭档项目 `/moshi/health` 返回 status=UP,db=UP；本人 `/score-management/health` 返回 status=UP,db=UP |
| AI-07 | 2026-12-28 | 课程设计仓库规范化 | 按课程设计四份文件要求重构仓库：README（题目编号/技术栈/运行/数据库/目录/AI 声明）、docs/需求、docs/设计、docs/测试、db/、AI_LOG.md | 需求规格说明书、架构设计说明书、数据库设计说明书、接口清单、测试用例集、测试报告、缺陷登记与回归记录、db/01_schema.sql、db/02_data.sql、AI_LOG.md；代码增加密码 MD5 摘要与课程索引 | 采纳并逐项核对目录；**修改**：`user.password` 改用 MD5 摘要（`PasswordUtil`），测试账号仍可用 123456 登录；score 增加 `idx_score_course(course_name)`；`InitDb` 支持默认执行 db 下两个脚本 | 2026-12-28 回归：建库脚本执行成功；教师/学生登录跳转、统计 70.0/60.0%、学生 85/78/81.5、`/health` 均正常 |
| AI-08 | 2026-12-28 | 回应第一轮平台评语 | 按评语逐条检查：抽题编号、流程图代码块、LoginFilter 路径规则、测试账号说明、提交信息格式、DEPLOY.md 完整性 | 将 Mermaid 图改为闭合的纯文本流程图；在接口清单新增“过滤器配置”章节；在 db/02_data.sql 与 README 补充测试账号说明；重写完整的 DEPLOY.md；核对历史 commit 信息（均为 类型: 描述 或 PR 合并信息） | 采纳；未编造抽题编号（需本人提供实际抽题记录）；新增提交统一使用 `fix(docs):`/`docs(deploy):` 等格式；流程图代码块已用脚本核对全部成对 | 文档代码块检查通过（成对）；本次只改文档，不影响已部署应用 |
| AI-09 | 2026-12-30 | 回应第二轮平台评语 | 按评语处理：README 抽题编号同步、架构图数据流、web.xml 过滤器注释、测试账号权限、连接池注意事项、健康检查并发、统计表客户端排序、ScoreDao 去重、学生成绩分页、分页/性能测试 | README/需求/架构/数据库/接口/测试文档更新；新增 `CourseStats`、`ScoreDao.getStats/getByCourse/分页方法`；`ScoreServlet` 分页与统计明细；`stats.jsp` 可排序明细表；`myScores.jsp` 分页控件；web.xml 过滤器注释 | 采纳代码与文档改动；抽题编号仍未获得实际记录，README 与需求文档保持相同“待补录”表述；新增测试后实际部署验证 | 分页边界（page=0/abc/99）均返回第 1/1 页、2 条、平均 81.5；统计页 5 条明细与 70.0/60.0% 一致；健康检查 200 请求/20 并发 0 失败、平均 28.6ms |
| AI-09 | 2026-12-30 | 回应第二轮平台评语 | 按评语处理：README 抽题编号同步、架构图数据流、web.xml 过滤器注释、测试账号权限、连接池注意事项、健康检查并发、统计表客户端排序、ScoreDao 去重、学生成绩分页、分页/性能测试 | README/需求/架构/数据库/接口/测试文档更新；新增 `CourseStats`、`ScoreDao.getStats/getByCourse/分页方法`；`ScoreServlet` 分页与统计明细；`stats.jsp` 可排序明细表；`myScores.jsp` 分页控件；web.xml 过滤器注释 | 采纳代码与文档改动；抽题编号仍未获得实际记录，README 与需求文档保持相同“待补录”表述；新增测试后实际部署验证 | 分页边界（page=0/abc/99）均返回第 1/1 页、2 条、平均 81.5；统计页 5 条明细与 70.0/60.0% 一致；健康检查 200 请求/20 并发 0 失败、平均 28.6ms |

## 未采纳或拒绝的 AI 建议

| 日期 | AI 建议 | 处理 | 理由 |
| --- | --- | --- | --- |
| 2026-11-04 | 采用 Spring Boot 3 / Actuator 做健康检查 | 拒绝 | Spring Boot 3 使用 `jakarta.*`，与课程 Java EE 8 + Tomcat 9（`javax.*`）基线冲突 |
| 2026-11-04 | 使用 Docker / docker-compose 部署 | 拒绝（课程项目阶段） | 本机未安装 Docker，且课程实验阶段采用外置 Tomcat 9 部署；无法在本机验证的方案不采纳 |
| 2026-11-04 | 登录成功时 `session.invalidate()` 后重建 Session 防固定攻击 | 修订为不采用 | 该安全概念超出当前课程范围，按“不超出课程知识”要求改为直接创建 Session，并在测试报告“未覆盖”中如实说明 |
| 2026-11-04 | 使用 JSTL `fmt:formatNumber` 格式化分数 | 改用实体属性 | 本机 Tomcat 9 + JSTL 1.2 实测该标签格式化参数未生效（`85.0` 原样输出），改用 `Score.getScoreText()` 保证显示与测试可复现 |
| 2026-12-28 | 用 BCrypt/加盐强哈希存储密码 | 暂缓，采用 MD5 | 课程范围与实现复杂度考虑，先用 JDK 自带 MessageDigest；已在需求与缺陷记录中注明 MD5 局限，后续可升级 |

## 验证与留痕说明

1. 所有 AI 生成的代码均在本机 Maven 编译、部署到 Tomcat 9 后通过页面/HTTP 验证，统计结果经过手算复核。
2. 每次代码变更都通过 git commit 记录（见仓库提交历史）；关键节点：功能实现、按课程范围重构、实验报告、健康检查与部署文档、本次课程设计仓库整理。
3. 2026-12-28 的改动在 `docs/测试/缺陷登记与回归记录.md` 有对应条目（D-005、D-006、D-001 等）。
