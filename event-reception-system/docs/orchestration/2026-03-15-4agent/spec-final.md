# 2026-03-15 最终实现口径（A1 Spec）

## 1. 目标收口
本次变更只做两件业务口径调整：

1. **地区字段从人员迁移到活动**：省 / 市 / 区（当前代码里区字段名为 `county`）不再挂在 `Participant`，而是挂在 `EventActivity`。
2. **人员新增身份证号**：在人员主数据中新增身份证号，并按“同活动重复 + 跨活动时间重叠重复”规则校验。

本口径用于 backend / frontend / review 三线并行，避免各自理解不一致。

---

## 2. 地区字段迁移：最终口径

### 2.1 字段定义
地区字段最终归属为 **活动维度**，字段如下：

| 业务含义 | 实体归属 | 建议字段名 | 备注 |
|---|---|---|---|
| 省 | `EventActivity` | `province` | `VARCHAR(32)`，可空 |
| 市 | `EventActivity` | `city` | `VARCHAR(32)`，可空 |
| 区 | `EventActivity` | `county` | 延续当前代码命名，避免一次性连锁重命名 |

补充口径：
- 当前项目已有 `china-region-data.js`，前端继续沿用该联动数据源。
- 本轮**不强制**把 `county` 重命名为 `district`，避免波及数据库、模板、控制器、测试、样例数据过广。
- 三字段允许为空，原因：早期活动可能只录到省/市，或暂时未确认详细地区。

### 2.2 页面位置
**活动管理页 `/events`** 承接地区录入：

1. **新增活动表单**：
   - 在现有 `code / name / status / startDate / endDate / description` 基础上增加
     - `province`
     - `city`
     - `county`
2. **活动列表中的编辑表单**：
   - 同步增加上述三个字段
3. 前端交互方式：
   - 继续使用当前人员页已有的三级联动模式
   - 联动脚本迁移/复用到活动页

### 2.3 展示位置
地区展示以**活动卡片**为主，不再以人员卡片为主：

1. **活动列表卡片 metric-strip 中新增“活动地区”**
   - 展示格式：`省 / 市 / 区`
   - 空值展示规则：单字段为空时显示“未填”
2. **人员列表中不再展示个人地区**
   - 人员跟随所属活动理解地区信息
   - 如确需保留识别性，可在“所属活动”附近透出活动地区摘要，但不是本轮必须项

### 2.4 兼容处理
迁移必须考虑旧数据兼容，口径如下：

#### A. 数据层兼容
- 旧库中 `participant` 可能已经存在 `province/city/county` 数据。
- 新版本以 `event_activity.province/city/county` 为准。
- **迁移阶段允许 `participant` 老字段短期继续存在于数据库中，但业务代码不再读写它们。**
- 如果 backend 选择一次性移除实体字段，也可以；但数据库是否立即删列，不作为本轮前置条件。

#### B. 数据回填建议
对已存在数据，推荐按以下原则回填：
- 若某活动下人员的地区高度一致，则可将该活动回填为该地区。
- 若同一活动下历史人员地区不一致，则**不自动猜测**，活动地区留空，交由运营在活动页手工确认。

#### C. 页面兼容
- 人员页提交/编辑接口停止接收 `province/city/county`
- 活动页开始接收 `province/city/county`
- 样例数据初始化可不强制补地区，但若补，优先补到活动

#### D. 业务解释口径
本次迁移表达的是：
- **地区是“活动接待区域/归属区域”信息，不是“人员户籍/来源地”信息。**
- 所以后续地区筛选、导出、接站组织，统一以活动地区为准。

---

## 3. 人员新增身份证号：最终口径

### 3.1 字段定义
在 `Participant` 增加：

| 业务含义 | 实体归属 | 建议字段名 | 建议类型 | 备注 |
|---|---|---|---|---|
| 身份证号 | `Participant` | `idCardNo` | `VARCHAR(18)` | 可空 |

补充口径：
- 存储前建议做 `trim()` 和大写化（最后一位 `x` → `X`）。
- 本轮只支持中国大陆 18 位身份证号规则；15 位老身份证**不建议支持**，如要录可先人工升级为 18 位后再录。

### 3.2 页面位置
**人员管理页 `/participants`** 承接身份证号录入与维护：

1. **新增人员表单** 增加 `idCardNo`
   - 推荐放在 `phone` 前后，形成“姓名 / 性别 / 类别 / 日期 / 身份证号 / 电话”这组主识别字段
2. **人员列表中的编辑表单** 增加 `idCardNo`
3. **人员详情卡片展示** 增加“身份证号”展示块
4. **底部 actions 区** 可增加简短摘要：`身份证号：xxx`
   - 若考虑隐私，可只显示脱敏值（例如 `4401**********1234`）
   - 本轮是否脱敏可由 frontend 决定，但 review 需确认前后一致

### 3.3 展示位置
至少覆盖以下两处：
- 人员卡片 `metric-strip` 中新增“身份证号”
- 人员卡片底部 `actions` / 摘要区新增身份证号简述

空值展示统一为：`未填写`

---

## 4. 身份证号冲突规则：精确定义

这是本轮最关键的后端口径，必须以服务端校验为准，前端提示为辅。

### 4.1 预处理规则
对提交的 `idCardNo` 先做标准化：

1. `null` 或空字符串 -> 视为“未填写”
2. 去掉首尾空格
3. 英文字母统一转大写

标准化后的值参与后续所有校验与落库。

### 4.2 空值处理
- **空身份证号允许保存**
- 空值之间**不冲突**
- 即：多人不填身份证号，不拦截

### 4.3 同活动内重复规则
若 A、B 两条人员记录：
- `event_id` 相同
- 标准化后的 `idCardNo` 非空且相同
- A、B 不是同一条记录

则判定为**冲突，不允许保存**。

错误口径建议：
- `同一活动下身份证号不可重复`
- 若要更具体：`该身份证号已存在于当前活动的其他人员记录中`

### 4.4 跨活动时间重叠重复规则
若 A、B 两条人员记录：
- 所属活动不同
- 标准化后的 `idCardNo` 非空且相同
- 两个活动时间区间重叠

则判定为**冲突，不允许保存**。

#### 时间重叠定义
活动时间区间基于 `EventActivity.startDate` 与 `EventActivity.endDate`。

两个活动 `E1`、`E2` 重叠，当且仅当：

`E1.startDate <= E2.endDate && E2.startDate <= E1.endDate`

说明：
- 边界相等视为重叠
- 即同一天交叉也算冲突

错误口径建议：
- `该身份证号已存在于时间重叠的其他活动中，不可重复参会`

### 4.5 不重叠活动允许重复
若身份证号相同，但所属活动时间**完全不重叠**，则允许保存。

这表达的业务含义是：
- 同一个人可以参加不同批次活动
- 但不能被系统登记为同时参加两个时间重叠的活动

### 4.6 编辑场景规则
更新人员时：
- 查询冲突记录时必须排除自己当前这条记录 `id != currentId`
- 否则会造成“自己与自己冲突”的误判

### 4.7 格式校验建议
建议后端至少做**基础格式校验**：
- 正则：`^[1-9]\d{16}[0-9X]$`
- 小写 `x` 在预处理后转为 `X`

建议级别：
1. **本轮最低要求**：18 位格式正则校验
2. **增强建议**：增加身份证校验码校验（最后一位校验位算法）

若时间不足，本轮先落“正则 + 冲突规则”，校验码算法可后补。

错误口径建议：
- `身份证号格式不正确，请输入18位大陆身份证号`

### 4.8 数据库约束口径
数据库层**不建议**直接加 `UNIQUE(id_card_no)`：
- 因为“跨活动不重叠允许重复”无法靠单列唯一约束表达
- “同活动不可重复”理论上可用 `(event_id, id_card_no)` 唯一索引，但会与空值、多库兼容、迁移节奏耦合

最终建议：
- **以服务层校验为主**
- 如要加数据库约束，仅可考虑 `(event_id, id_card_no)` 辅助兜底，但不是本轮必做项

---

## 5. backend / frontend / review 各自应改哪些文件

以下是建议的最小变更面，供三线并行时对齐。

### 5.1 Backend 应修改

#### 实体 / 仓储 / 服务
1. `src/main/java/com/example/eventreception/domain/entity/EventActivity.java`
   - 新增 `province/city/county`
2. `src/main/java/com/example/eventreception/domain/entity/Participant.java`
   - 删除或停用 `province/city/county`
   - 新增 `idCardNo`
3. `src/main/java/com/example/eventreception/service/EventService.java`
   - `EventForm` 增加地区字段
   - `apply()` 写入活动地区
4. `src/main/java/com/example/eventreception/service/ParticipantService.java`
   - `ParticipantForm` 删除地区字段、增加 `idCardNo`
   - `apply()` 增加身份证号标准化、格式校验、冲突校验
5. `src/main/java/com/example/eventreception/repository/ParticipantRepository.java`
   - 增加按身份证号、活动、排除自身等查询方法，供冲突校验使用
6. `src/main/java/com/example/eventreception/repository/EventActivityRepository.java`
   - 如需辅助查询重叠活动，可增加对应查询方法；也可在 service 内用现有方法/全量遍历实现
7. `src/main/java/com/example/eventreception/controller/DashboardController.java`
   - `/events` 的 create/update 参数增加地区字段
   - `/participants` 的 create/update 参数删除地区字段，增加 `idCardNo`

#### 样例 / 文档 / SQL
8. `src/main/java/com/example/eventreception/config/SampleDataInitializer.java`
   - 样例活动可补地区
   - 样例人员可补身份证号（注意避免冲突）
9. `docs/schema.sql`
   - 更新 `event_activity` 与 `participant` 表结构说明

#### 测试
10. `src/test/java/com/example/eventreception/service/ParticipantServiceTest.java`
   - 原地区测试需要改为身份证号与冲突规则测试
11. 如有必要新增测试类：
   - 同活动重复拦截
   - 跨活动时间重叠拦截
   - 跨活动不重叠允许
   - 空身份证号允许
   - 小写 x 转大写
   - 编辑自身不误判

### 5.2 Frontend 应修改
1. `src/main/resources/templates/events/index.html`
   - 活动新增/编辑表单增加 `province/city/county`
   - 活动卡片增加地区展示
   - 复用地区联动脚本
2. `src/main/resources/templates/participants/index.html`
   - 移除地区录入、地区展示、地区文案
   - 新增身份证号录入、展示、文案
3. `src/main/resources/static/js/china-region-data.js`
   - 数据源无需改；仅复用
4. （如需要）抽取通用地区联动脚本
   - 但本轮不是必须，可直接先在活动页复制可运行逻辑

### 5.3 Review 应重点检查
1. `src/main/resources/templates/events/index.html`
   - 地区字段是否在新增、编辑、展示三处齐全
2. `src/main/resources/templates/participants/index.html`
   - 是否已完全去掉“人员地区”口径
   - 是否已完整加入“身份证号”口径
3. `src/main/java/com/example/eventreception/service/ParticipantService.java`
   - 是否真的做了服务端校验，而不是只做前端提示
4. `src/test/java/com/example/eventreception/service/ParticipantServiceTest.java`
   - 是否覆盖关键冲突场景
5. 全项目英文文案残留
   - 尤其活动页/人员页新增内容是否仍有英文提示

---

## 6. 验收标准

### 6.1 活动地区验收
- 在活动页可新增活动地区（省 / 市 / 区）
- 在活动页可编辑活动地区
- 活动列表可正确展示地区
- 人员页不再录入个人地区
- 人员页不再把地区当作个人字段展示

### 6.2 人员身份证号验收
- 在人员页可新增身份证号
- 在人员页可编辑身份证号
- 人员卡片可展示身份证号（或脱敏值）
- 空身份证号可正常保存

### 6.3 冲突规则验收
- 同活动内相同身份证号，新增失败
- 同活动内相同身份证号，编辑为冲突值失败
- 不同活动但活动时间重叠，相同身份证号新增失败
- 不同活动且活动时间不重叠，相同身份证号允许保存
- 空身份证号不参与冲突校验
- 小写 `x` 能标准化为大写 `X`
- 更新本人记录时不应误报冲突

### 6.4 错误提示验收
- 格式错误时给出清晰中文提示
- 冲突时给出清晰中文提示
- 提示不应只显示 Spring 默认异常堆栈式文案

---

## 7. 最小回归点

本轮最小回归不要只测新字段，要确认没把原流程带坏。

### 7.1 活动管理回归
- 活动可正常新增/编辑/删除
- 开始日期晚于结束日期仍能正确拦截

### 7.2 人员管理回归
- 人员可正常新增/编辑/删除
- `stayNights` 仍按参会日期正确计算
- 活动关联、性别、类别、电话、备注不受影响

### 7.3 下游页面回归
- `/allocations` 页面仍能正常加载并分配
- `/materials` 页面仍能正常加载
- `/dashboard` 页面仍能正常加载

说明：地区从人员迁走后，不应影响住宿分配、物资统计、首页看板的既有逻辑，因为这些模块当前并未直接依赖 `participant.province/city/county`。

---

## 8. 实施顺序建议
1. Backend 先改实体 / form / controller / service 校验 / tests
2. Frontend 再改活动页与人员页模板
3. Review 最后对照本 spec 做场景验收与文案扫尾

---

## 9. handoff
- **给 backend：** 先把 `EventActivity` 地区字段和 `Participant.idCardNo` 落库，并在 `ParticipantService` 一次性补齐标准化、格式校验、同活动冲突、跨重叠活动冲突这四层规则。
- **给 frontend：** 把地区联动完整迁到活动页，同时从人员页彻底移除地区口径，改成身份证号录入/编辑/展示，并把页面文案同步收口为中文。
- **给 review：** 严格按“新增、编辑、冲突、空值、时间重叠、不重叠放行、旧文案清理”这七类场景逐项验收，不要只看 happy path。
