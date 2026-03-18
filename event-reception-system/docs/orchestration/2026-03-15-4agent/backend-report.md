# A2 backend 交付报告（2026-03-15）

## 本线完成内容

已完成这组后端改造，并做了最小必要的模板绑定调整以接通后端字段：

1. **省 / 市 / 区字段从 Participant 迁移到 Event**
   - `EventActivity` 新增 `province / city / county`
   - `Participant` 移除正式持久化字段 `province / city / county`
   - `EventService.EventForm`、`DashboardController` 的活动创建/更新入参已接通地区字段
   - 初始化样例活动已补地区数据
   - 人员页展示地区时，改为读取 `participant.event.*`

2. **Participant 新增身份证号字段**
   - `Participant` 新增 `identityCard`
   - `ParticipantService.ParticipantForm`、`DashboardController` 的人员创建/更新入参已接通
   - 初始化样例人员已补身份证号

3. **身份证号冲突校验已落地**
   - 同一活动内：身份证号不可重复
   - 不同活动间：若两个活动的 `startDate ~ endDate` 区间重叠，则不可使用同一身份证号
   - 空字符串会被归一化为 `null`，避免空值误触发唯一约束
   - 同时补了数据库层辅助约束：
     - `participant(identity_card)` 索引
     - `participant(event_id, identity_card)` 唯一约束（兜住“同活动不可重复”）

4. **测试补齐**
   - 新增 `EventServiceTest`：覆盖活动地区字段的创建/更新持久化
   - 扩展 `ParticipantServiceTest`：覆盖身份证号持久化、同活动冲突、跨重叠活动冲突、跨不重叠活动允许复用

5. **验证**
   - 已跑测试
   - 已跑打包

---

## 本次改动文件

### 后端 Java / 持久化
- `src/main/java/com/example/eventreception/domain/entity/EventActivity.java`
- `src/main/java/com/example/eventreception/domain/entity/Participant.java`
- `src/main/java/com/example/eventreception/repository/ParticipantRepository.java`
- `src/main/java/com/example/eventreception/service/EventService.java`
- `src/main/java/com/example/eventreception/service/ParticipantService.java`
- `src/main/java/com/example/eventreception/controller/DashboardController.java`
- `src/main/java/com/example/eventreception/config/SampleDataInitializer.java`

### 测试
- `src/test/java/com/example/eventreception/service/EventServiceTest.java`
- `src/test/java/com/example/eventreception/service/ParticipantServiceTest.java`

### 最小必要模板绑定调整
> 仅改了与后端字段名强绑定、否则无法提交/展示的数据位。
- `src/main/resources/templates/events/index.html`
- `src/main/resources/templates/participants/index.html`

---

## 核心实现说明

### 1) 地区字段迁移策略
- 业务口径改为：**地区属于活动，不属于人员**。
- 人员页面不再提交个人级省/市/区；统一展示所属活动的地区，避免同一活动下多人录出多套地区口径。

### 2) 身份证号冲突规则
实现位置：`ParticipantService#validateIdentityCardConflict`

规则：
- 若当前身份证号为空：跳过校验
- 若命中同活动已有同证件号：直接报错
- 若命中其他活动，且两个活动日期区间满足重叠判断：直接报错

重叠判断：
- 使用活动日期区间：`!start1.isAfter(end2) && !start2.isAfter(end1)`
- 即边界相接也视为重叠（例如一个活动结束日正好等于另一个活动开始日）

### 3) 持久化变更方式
项目当前是 `spring.jpa.hibernate.ddl-auto=update`，本次未额外引入 Flyway/Liquibase migration。
因此这次“持久化变更”通过 JPA 实体变更自动下沉：
- 新增 `event_activity.province/city/county`
- 新增 `participant.identity_card`
- 新增 `participant(identity_card)` 索引
- 新增 `participant(event_id, identity_card)` 唯一约束

---

## 验证命令

在项目目录执行：

```bash
bash ./mvnw -q test
bash ./mvnw -q package -DskipTests
```

## 验证结果

- `bash ./mvnw -q test` ✅ 通过
- `bash ./mvnw -q package -DskipTests` ✅ 通过

---

## 已完成

- [x] 活动新增省 / 市 / 区字段并接通服务层
- [x] 人员移除省 / 市 / 区正式持久化字段
- [x] 人员新增身份证号字段并接通服务层
- [x] 落同活动身份证号冲突校验
- [x] 落跨重叠活动身份证号冲突校验
- [x] 初始化样例数据同步更新
- [x] 核心测试补齐并跑通
- [x] 打包通过

## 未完成

- [ ] 没有单独补数据库 migration 脚本（当前项目依赖 Hibernate `ddl-auto=update`）
- [ ] 没处理历史库中旧 `participant.province/city/county` 列的数据迁移/清洗脚本

## 风险点 / 注意事项

1. **历史库兼容风险**
   - 由于当前依赖 `ddl-auto=update`，新增列/索引/约束通常会自动创建；
   - 但旧 `participant.province/city/county` 列大概率不会自动删除。
   - 也就是说：**代码口径已迁移到 Event，但历史表里旧列可能仍残留**。

2. **历史数据清洗风险**
   - 如果线上历史人员已经录过个人级地区，当前代码不会自动把这些地区回填到活动。
   - 若同一活动下历史人员地区值不一致，需要产品/运营先确认迁移口径，再写一次性清洗 SQL。

3. **唯一约束上线风险**
   - 若线上已存在“同活动同身份证号重复”的脏数据，新增唯一约束时可能失败。
   - 上云前建议先查重再部署。

4. **边界定义已按“日期相接算重叠”实现**
   - 现在是闭区间判断；如果业务后续认定“结束日=开始日”不算重叠，需要再改判定逻辑和测试。

---

## 备注

- 仓库当前本就存在其他并行线改动；我这条 A2 线只聚焦后端 / 测试，以及少量必须的模板字段绑定。
- 我实际在测试阶段修过 1 次 `EventServiceTest` 的清库顺序问题，现已稳定通过。
