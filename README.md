# 天机学堂 · 在线学习平台

> 基于 Spring Cloud Alibaba 的微服务在线学习平台，覆盖「课程生产 → 用户学习 → 学习激励 → 交易支付」的完整业务闭环。

Java 11 · Spring Boot 2.7.2 · Spring Cloud 2021.0.3 · Spring Cloud Alibaba 2021.0.1.0 · MyBatis-Plus 3.4.3

---

## 一、项目简介

天机学堂是一个面向在线教育场景的微服务项目，支持课程上架、媒资管理、在线学习、考试评测、学习激励（积分 / 签到 / 排行榜）、课程问答、购物车与订单等业务。

项目拆分为 **17 个 Maven 模块**、**11 个业务微服务**，使用 Nacos 做注册与配置中心，Spring Cloud Gateway 统一网关鉴权，OpenFeign 完成服务间调用，RabbitMQ 做异步解耦，Redis 做缓存与排行榜，Elasticsearch 做课程搜索，Seata 保障下单链路分布式事务。

---

## 二、技术栈

| 分类 | 技术 |
| --- | --- |
| 基础框架 | Spring Boot 2.7.2、Spring Cloud 2021.0.3、Spring Cloud Alibaba 2021.0.1.0 |
| 微服务 | Nacos（注册 / 配置中心）、Spring Cloud Gateway、OpenFeign、Sentinel |
| 持久层 | MyBatis-Plus 3.4.3、MySQL 8、Druid |
| 缓存 | Redis、Redisson、Spring Data Redis |
| 消息队列 | RabbitMQ（Spring AMQP） |
| 分布式事务 | Seata 1.5（AT 模式） |
| 搜索 | Elasticsearch、Kibana |
| JVM / 构建 | JDK 11、Maven 3.9 |
| 任务调度 | XXL-Job |
| 认证鉴权 | 自研 JWT 鉴权组件（tj-auth） |
| 对象存储 | 腾讯云 COS |
| 接口文档 | Swagger / Knife4j |

---

## 三、系统架构

```mermaid
flowchart LR
    U[浏览器 / 小程序] --> G[网关 gateway :10010<br/>路由 / 鉴权 / 限流]
    G --> A[auth :8081]
    G --> US[user :8082]
    G --> C[course :8086]
    G --> L[learning :8090]
    G --> E[exam :8089]
    G --> M[media :8084]
    G --> T[trade :8088]
    G --> P[pay :8087]
    G --> PR[promotion :8092]
    G --> R[remark :8091]
    G --> S[search :8083]
    G --> MS[message :8085]
    G --> D[data :8093]

    A & US & C & L & E & T & P & PR & R & S & MS & D --> N[(Nacos)]
    L & C & E & T & P --> MQ[(RabbitMQ)]
    L & C & E & T & PR --> RE[(Redis)]
    C & S & T & US --> DB[(MySQL)]
    S --> ES[(Elasticsearch)]
    T & P --> SEATA[(Seata)]
```

### 服务端口

| 模块 | 端口 | 说明 |
| --- | --- | --- |
| tj-gateway | 10010 | 统一网关 |
| tj-auth | 8081 | 认证鉴权 |
| tj-user | 8082 | 用户、学员、教师 |
| tj-search | 8083 | 课程搜索（ES） |
| tj-media | 8084 | 媒资上传、视频播放 |
| tj-message | 8085 | 站内信、短信 |
| tj-course | 8086 | 课程、目录、上架 |
| tj-pay | 8087 | 支付 |
| tj-trade | 8088 | 购物车、订单 |
| tj-exam | 8089 | 题库、考试评测 |
| tj-learning | 8090 | 学习中心、笔记、积分、签到 |
| tj-remark | 8091 | 问答、点赞、评价 |
| tj-promotion | 8092 | 优惠券、促销 |
| tj-data | 8093 | 数据统计 |

### 模块划分

```
tjxt
├── tj-common    公共工具、全局异常、MyBatis / Jackson / MQ 自动配置
├── tj-api       跨服务 Feign 接口与 DTO（CourseClient、ExamClient、LearningClient...）
├── tj-auth      认证鉴权（auth-common + auth-service + resource-sdk）
├── tj-gateway   Spring Cloud Gateway 网关
├── tj-user      用户 / 学员 / 教师
├── tj-course    课程与目录（章、节）、上架
├── tj-media     媒资、视频播放签名
├── tj-search    课程搜索（ES + MQ 增量同步）
├── tj-learning  学习记录、学习计划、积分、排行榜、签到、笔记
├── tj-exam      题库管理、考试评测
├── tj-trade     购物车、订单
├── tj-pay       支付
├── tj-promotion 优惠券、促销
├── tj-message   消息中心
├── tj-data      数据统计
└── tj-remark    问答、评论、点赞
```

---

## 四、核心功能与技术亮点

### 1. 学习中心（tj-learning）

- **学习记录**：视频学习进度采用「Redis 缓存 + Redisson 延迟任务」异步落库，避免频繁写库；学习时长通过心跳上报，`moment ≥ 50%` 判定小节学完，自动累计课表进度。
- **学习计划**：按周设置学习频率，结合签到日历计算完成度。
- **积分体系**：5 种积分类型（学习 / 签到 / 问答 / 笔记 / 评价），不同类型有不同单日上限，`points_record` 流水 + `points_board` 排行榜。
- **积分排行榜**：Redis ZSet 维护当前赛季实时榜单，XXL-Job 定时将赛季数据持久化到 `points_board_season` 并按赛季分表，解决排行榜无限增长问题。
- **签到**：Redis BitMap 存储当月签到记录，一个用户一个月只占一个位图，位运算统计连续签到天数；连续 7 / 14 / 28 天额外奖励。

### 2. 学习笔记（tj-learning）

- **发布 / 隐藏 / 删除**：`is_private`、`hidden`、`hidden_time`、`release_time` 区分「对外可见」与「作者可见」。
- **笔记采集（copy-on-gather）**：采集不是加关联表，而是**复制一份到采集者名下**（`gather_id` 指向原笔记），用自引用做溯源；`UNIQUE KEY (user_id, gather_id)` 保证同一用户对同一篇笔记只能采集一次（利用 MySQL 唯一索引允许多个 NULL 的特性，作者自己的原创笔记 `gather_id` 为 NULL 不受限制）。
- **引用次数**：`collect_times` 冗余计数，采集 / 取消采集时原子更新。
- **列表查询**：支持按课程、小节、作者、关键字（LIKE）分页，管理端支持按状态、时间范围筛选。
- **积分联动**：发布笔记发 MQ 消息给学习积分服务，每次 +4 分。

### 3. 考试评测（tj-exam）

- **数据模型**：`exam`（考试记录）+ `exam_subject`（答题明细），`bit(1)` 存布尔，雪花 ID 主键。
- **开考**：按 `section_id` 查 `question_biz` 关联题目 → 批量查 `question` / `question_detail` 组装题目（不含标准答案）→ 复用未交卷的考试记录，避免「同一场考试两条记录」。
- **只能考一次**：`once_key` 字段（练习为 NULL、考试填 1）+ 唯一索引 `uk_user_section_once(user_id, section_id, once_key)`，在数据库层兜底。
- **交卷幂等**：`UPDATE exam SET score=?, total_score=?, submit_time=? WHERE id=? AND submit_time IS NULL`，并发下只有一个请求能更新成功。
- **自动批阅**：`ExamSubmitDTO{ id, examDetails:[{questionId, answer, questionType}] }`，批量查标准答案，多选答案排序后比较；批阅结果批量写入 `exam_subject`，并累加 `question.answer_times / correct_times`。
- **跨服务联动**：交卷后通过 Feign 通知 learning 服务新增学习记录（考试小节也计入学习进度），并触发学习积分。
- **考试记录查询**：分页按提交时间倒序；详情接口校验记录归属，避免越权查看他人答案。

### 4. 课程与搜索（tj-course / tj-search）

- 课程生产分「草稿 → 审核 → 上架」状态机，目录支持章 / 节两级、小节类型（视频 / 考试）。
- 课程上架 / 下架通过 MQ 同步 Elasticsearch 索引，搜索支持关键字、分类、价格区间、排序。

### 5. 交易链路（tj-trade / tj-promotion / tj-pay）

- 优惠券领取、核销、订单创建与支付。
- 下单扣库存 / 券核销使用 **Seata AT 模式** 保证分布式事务一致性。

### 6. 认证与网关

- tj-auth 提供无状态 JWT 认证，资源服务通过 `tj-auth-resource-sdk` 解析用户上下文。
- 网关统一鉴权、路由转发、全局异常处理（业务异常统一返回 HTTP 200 + `code`）。

---

## 五、本地运行

### 1. 依赖中间件

| 组件 | 说明 |
| --- | --- |
| JDK 11 | 编译运行 |
| Maven 3.9 | 构建（`mvn clean package -DskipTests`） |
| MySQL 8 | 各服务独立库：`tj_user`、`tj_course`、`tj_learning`、`tj_exam`... |
| Redis 6 | 缓存 / 排行榜 / 位图 |
| RabbitMQ 3.8 | 异步消息 |
| Nacos 2.1 | 注册中心 + 配置中心 |
| Seata 1.5 | 分布式事务（下单链路） |
| Elasticsearch 7.x + Kibana | 课程搜索 |
| XXL-Job | 定时任务调度 |
| 腾讯云 COS | 媒资存储（可选） |

### 2. 配置说明

> 仓库中的 `bootstrap.yml` 已对第三方云服务凭据做**脱敏处理**（腾讯云 SecretId / SecretKey、阿里云 AccessKey、支付私钥等已替换为占位符），运行前请填写自己的凭据。

- 各服务通过 `bootstrap.yml` 连接 Nacos，配置从 Nacos 的 `shared-*.yaml` 与 `{service}-dev.yaml` 读取。
- 需要准备的 Nacos 配置：`shared-spring.yaml`、`shared-mybatis.yaml`、`shared-redis.yaml`、`shared-mq.yaml`、`shared-seata.yaml`、`shared-xxljob.yaml`、`shared-feign.yaml`、`shared-logs.yaml` 以及各服务的 `xxx-service-dev.yaml`。

### 3. 启动

```bash
# 1. 启动中间件（MySQL / Redis / RabbitMQ / Nacos / Seata / ES / XXL-Job）
# 2. 编译
mvn clean package -DskipTests
# 3. 按依赖顺序启动（示例）
java -jar tj-auth/tj-auth-service/target/*.jar
java -jar tj-user/target/*.jar
java -jar tj-course/target/*.jar
java -jar tj-learning/target/*.jar
java -jar tj-exam/target/*.jar
java -jar tj-gateway/target/*.jar
```

网关默认端口 `10010`，前端请求经网关路由到各服务（如 `/ls/**` → learning-service，`/es/**` → exam-service）。

---

## 六、目录结构（以学习中心为例）

```
tj-learning
├── controller     学习记录、学习计划、积分、签到、笔记、管理端接口
├── service        业务逻辑（impl 下为具体实现）
├── mapper         MyBatis-Plus Mapper
├── domain
│   ├── po         与表结构一一对应的实体
│   ├── dto        请求入参
│   ├── vo         返回视图对象
│   └── query      分页查询条件
├── mq             RabbitMQ 生产者 / 消费者
├── handler        延迟任务、定时任务
└── utils          业务工具类
```

---

## 七、说明

- 本项目为学习实践项目，基于课程需求独立完成编码实现，部分基础框架与公共组件来自课程提供的初始工程。
- 仓库不包含真实生产凭据，`.gitignore` 已忽略 `target/`、`.idea/` 等构建与 IDE 产物。