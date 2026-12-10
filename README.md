# Dake 后端（demo）

Spring Boot 3.4.3 + Java 17 + Spring Data JPA + H2 文件数据库（可选切换 MySQL）。

## 运行

需要 JDK 17 或更高版本，并设置 `JAVA_HOME` 指向 JDK 目录。

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

如果已将 Maven 解压到项目的 `tools\apache-maven-3.9.9`，也可直接运行 `.\build.cmd` 和 `.\run.cmd`。

服务地址：`http://localhost:8081`

## 数据存储

- 数据库文件：`./data/dake.mv.db`（H2，零安装）
- H2 控制台：`http://localhost:8081/h2-console`（仅本机可访问）
  - JDBC URL：`jdbc:h2:file:./data/dake;AUTO_SERVER=TRUE`
  - 用户名：`sa`
  - 密码：留空

数据目录由 `application.properties` 的 `app.data-dir` 配置，默认 `./data`，启动时自动创建。

主要表：

| 表 | 说明 |
|---|---|
| `students` | 学生账号、BCrypt 密码、登录心跳次数 |
| `timing_experiments` | 计时实验，同一实验支持多次尝试（`attempt`） |
| `timing_experiment_steps` | 计时实验的步骤时间 |
| `scoring_experiments` | 评分实验、分数、排名 |
| `quiz_results` | 答题记录 |

## Unity 兼容接口

原有 6 个接口的 URL、请求字段和 `{"status":"success|error","message":"..."}` 返回格式保持不变，Unity 端不用改。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/register` | 注册，密码使用 BCrypt 哈希 |
| POST | `/api/login` | 登录 |
| POST | `/api/heartbeat` | 心跳，登录时长 +1 |
| POST | `/api/record-experiment-time` | 记录实验开始/结束/提示点击时间 |
| POST | `/api/addErrorCount` | 错误次数 +1 |
| POST | `/api/record-step-time` | 记录实验步骤时间 |

### 计时实验的多次尝试

- 第一次调用 `startTime` 会创建第 1 次尝试。
- 如果同一实验已经调用过 `startTime`，再次调用会创建下一次尝试（`attempt + 1`）。
- `addErrorCount` 和 `record-step-time` 总是记录到该实验**最新一次**尝试。
- **实验二（`检测端口扫描攻击`）专属校验**：需先开始实验 → 完成有效检测步骤（`tcp S`）→ 才能答题与结束；完成后记录锁定不再新建尝试，且 `/api/record-experiment-time` 额外返回 `experimentState`（`started` / `detected` / `completed`）。
- `/api/record-experiment-time` 的请求体：

```json
{
  "username": "student1",
  "experimentType": "timing",
  "experimentId": "exp1",
  "timeType": "startTime"
}
```

`experimentType` 可选 `timing` 或 `scoring`；`timeType` 可选 `startTime`、`endTime`、`hintClickTime`。

## 新增接口（阶段 3）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/record-quiz-result` | 记录一道题的答题结果 |
| POST | `/api/submit-quiz` | 服务端判题（本次新增） |
| POST | `/api/submit-score` | 提交评分实验分数，自动计算排名 |
| GET | `/api/leaderboard` | 排行榜（本次新增） |
| GET | `/api/admin/students` | 学生汇总列表 |
| GET | `/api/admin/students/{username}` | 单个学生详情 |
| GET | `/api/admin/dashboard` | 综合数据大屏（本次新增，需 X-Admin-Token） |
| GET | `/download/excel` | 用数据库真实数据生成 Excel |

答题结果请求体：

```json
{
  "username": "student1",
  "questionId": 1,
  "isCorrect": true
}
```

也兼容旧字段名 `correct`。

评分提交请求体：

```json
{
  "username": "student1",
  "experimentId": "quiz",
  "score": 90
}
```

返回示例：

```json
{"status":"success","message":"评分提交成功","rank":1}
```

排名规则：分数从高到低，同分并列（例如 100、100、90 的排名是 1、1、3）。

排名计算在单个应用实例内串行执行。如果以后部署多个后端实例，需要改成数据库锁或 Redis 分布式锁。

### 服务端判题、排行榜与监控大屏（本次新增）

原有 6 个接口和阶段 3 的接口**行为完全没变**，下面是纯新增能力。

**服务端判题 `POST /api/submit-quiz`**

客户端只提交答案，对错由后端按题库判定，并按 `record-quiz-result` 的方式把答题结果落库。请求/返回：

```json
{"username":"student1","questionId":1,"answer":"不要点击陌生链接"}
```

```json
{"status":"success","message":"回答正确","isCorrect":true}
```

题库中不存在的题目返回 `{"status":"error","message":"题目不存在"}`。题库在 `application.properties` 配置，留空时使用内置示例题库：

```properties
app.quiz-answers.1=不要点击陌生链接
app.quiz-answers.2=定期更新系统补丁
```

> 部署时请把示例题库替换成真实题目；答案只在后端保存，不再由客户端上报。

**排行榜 `GET /api/leaderboard?limit=10`**

按“各评分实验分数之和”降序，同分并列（1、1、3 规则），默认前 10 名，`limit` 上限 100。返回：

```json
{"status":"success","data":[{"rank":1,"username":"student1","score":110}]}
```

**综合数据大屏 `GET /api/admin/dashboard`**

合并实时指标与历史统计，受既有的 `X-Admin-Token` 拦截器保护：

```json
{
  "status": "success",
  "onlineUsers": 3,
  "totalHeartbeats": 57,
  "totalRegistered": 12,
  "averageScore": 82.5,
  "topStudent": "student1 (110分)",
  "errorAlerts": {"检测端口扫描攻击": 4}
}
```

`onlineUsers` 为最近 1 分钟内有心跳的人数，`totalHeartbeats` 为进程内累计心跳次数，`errorAlerts` 为各实验的累计错误次数。这三项是**内存态实时指标**，进程重启后会清空；历史数据仍来自数据库（登录时长、评分、错误次数等已照常落库）。

### 管理端令牌

在 `application.properties` 设置：

```properties
app.admin-token=换成你自己的令牌
```

设置后，`/api/admin/**` 需要请求头：

```text
X-Admin-Token: 换成你自己的令牌
```

留空表示不校验。`/download/excel` 保持公开，和以前一样；如果也需要保护，把 `/download/excel` 加到 `WebConfig` 的拦截路径即可。

### Excel 内容

`/download/excel` 现在根据数据库实时生成，包含 4 个 Sheet：

- `学生汇总`
- `计时实验`
- `评分实验`
- `答题记录`

## 旧版 JSON 数据迁移

如果还有旧的 `用户名.json` 数据：

1. 把 JSON 文件放到 `./data/`；
2. 把 `application.properties` 里的 `app.import-legacy-json` 改成 `true`；
3. 启动一次，日志会显示导入结果；导入完成后可以改回 `false`。

旧版明文密码会在导入或首次登录时自动升级为 BCrypt。旧 JSON 中同一实验的多条记录会按顺序补成第 1、2、3 次尝试。

## 从阶段 2 升级

如果已经用阶段 2 的版本生成过 `data/dake.mv.db`，直接启动即可：

- 新增的 `attempt` 列会自动填 1；
- 启动时会自动删除旧的“一个学生一个实验只能有一条记录”的唯一约束；
- 原有学生、实验、答题数据都会保留。

## 测试

```powershell
.\mvnw.cmd test
```

当前覆盖：注册、重复注册、密码错误、心跳、实验时间、多次尝试、错误次数、步骤时间、答题、评分排名、管理端令牌、Excel 导出。

## 切换到 MySQL（可选）

默认使用 H2，不需要安装数据库。项目已内置 MySQL 驱动和配置（`application-mysql.properties`），装好 MySQL 后启动时启用 `mysql` profile 即可：

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="你的MySQL密码"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
# 或打包后：java -jar target\demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql
```

- 数据库 `dake` 不存在时自动创建，表结构由 JPA 自动生成，实体和业务代码不用改；
- 还可以用 `DB_HOST`、`DB_PORT`、`DB_NAME` 环境变量修改连接地址；
- MySQL 模式下 H2 控制台自动关闭。

> 注意：MySQL 默认排序规则不区分大小写，`Student1` 和 `student1` 会被视为同一用户名。

阶段 2 的旧约束清理只针对 H2；如果是用阶段 2 的 MySQL 库升级，需要手动执行：

```sql
ALTER TABLE timing_experiments DROP INDEX uk_timing_student_experiment;
```
