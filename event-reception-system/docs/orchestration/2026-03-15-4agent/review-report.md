# 2026-03-15 A4 Review Report

项目：`event-reception-system`

目标：本轮只做审计 / 回归设计，不改业务代码；输出给 orchestrator 作为 Beta 收口清单。

---

## 1. 当前项目残留英文 UI 枚举 / 文案扫描

### 1.1 直接可见的英文文案 / 枚举残留

#### Dashboard
- `src/main/resources/templates/dashboard/index.html`
  - 页头 eyebrow 仍是 **`Reception dashboard`**。
  - `summary.status` 直接输出：
    - `th:text="|${summary.startDate} ~ ${summary.endDate} · ${summary.status}|"`
    - 如果 `summary.status` 还是 enum 原值，则前台会出现 `PUBLISHED / IN_PROGRESS / ...`。

#### Rooms
- `src/main/resources/templates/rooms/index.html`
  - 新建房间下拉：`th:text="${category}"`，会直接显示 `CATEGORY_A / CATEGORY_B`
  - 编辑房间下拉：`th:text="${category}"`，同上
  - 房间详情卡片：`th:text="${room.category}"`，会直接显示 `CATEGORY_A / CATEGORY_B`
  - 房间详情卡片：`th:text="${room.genderPolicy}"`，会直接显示 `MALE_ONLY / FEMALE_ONLY`
  - 编辑房间策略下拉：`th:text="${policy}"`，会直接显示 `MALE_ONLY / FEMALE_ONLY`

#### Materials
- `src/main/resources/templates/materials/index.html`
  - 物资定义“适用对象”下拉：直接显示 `PARTICIPANT_CATEGORY / ROOM_CATEGORY / ROOM`
  - 物资定义“适用编码/类别”下拉：直接显示 `CATEGORY_A / CATEGORY_B`
  - 物资定义列表：
    - `definition.targetType` 直接展示，用户会看到 `PARTICIPANT_CATEGORY / ROOM_CATEGORY / ROOM`
    - `definition.targetCode` 直接展示，用户会看到 `CATEGORY_A / CATEGORY_B`
  - 页面说明文案里也直接写了：`ROOM`、`PARTICIPANT_CATEGORY / ROOM_CATEGORY`
  - 活动汇总 badge 中会直接显示 `CATEGORY_A: 0 人 / CATEGORY_A: 0 间`

### 1.2 暂未发现或风险较低的点
- `events` 页的状态下拉已通过 `status.label` 中文化。
- `participants` 页性别 / 类别目前是手工判断显示中文，不是直接把 enum 原值渲染到 UI。
- `allocations` 页取消按钮里虽然用 `assignment.status.name() != 'CANCELLED'` 做判断，但这属于模板条件，不是直接对用户显示。

### 1.3 结论
本轮最明显、最容易被 Beta 演示直接看到的英文残留，优先级排序：
1. **Rooms 页枚举直出**（`CATEGORY_A / MALE_ONLY`）
2. **Materials 页 targetType / targetCode 直出**（`PARTICIPANT_CATEGORY / CATEGORY_A / ROOM`）
3. **Dashboard 页 `Reception dashboard` 与可能的状态原值直出**

---

## 2. 身份证号冲突规则需要覆盖的边界案例清单

### 2.1 当前现状判断
我在当前代码里未发现 `身份证号 / idCard / identityNo` 等正式字段：
- `Participant` 实体目前只有：姓名、性别、类别、入住日期、电话、省市县、备注
- `ParticipantService` / `DashboardController` 也没有身份证字段收口

这意味着：
- **身份证冲突规则目前大概率尚未正式落地**；
- 本节应作为下一步实现时必须补齐的测试设计，而不是对现有逻辑的回归验证。

### 2.2 建议覆盖的边界案例

#### A. 基础格式合法性
1. 18 位标准身份证号，前 17 位数字 + 最后一位数字
2. 18 位标准身份证号，最后一位为大写 `X`
3. 最后一位为小写 `x`，系统是否自动归一化为 `X`
4. 长度不足 18 位
5. 长度超过 18 位
6. 含空格、制表符、换行
7. 含中间空格或分隔符（如 `3701 01...`）
8. 含非法字符（字母、中文、符号）
9. 15 位旧身份证是否允许；如果不允许，要给出明确错误

#### B. 归一化 / 唯一性判定
10. 同一号码，大小写差异（`x` vs `X`）是否视为同一人
11. 同一号码，首尾空格差异是否视为同一人
12. 同一号码，前端格式不同但归一化后相同，是否拦截重复
13. 空字符串 / null 是否允许保存
14. 多个空值是否允许并存

#### C. 冲突范围（业务口径必须先定）
15. **全系统唯一**：同身份证不能出现在不同活动
16. **活动内唯一**：同身份证只限制同一活动内，跨活动允许
17. 已删除人员后，原身份证是否允许重用
18. “逻辑取消/归档”人员是否仍参与冲突判定
19. 从一个活动编辑到另一个活动时，是否触发冲突重校验

#### D. 新增 / 编辑场景
20. 新增时与现有人员冲突
21. 编辑本人其他字段，不改身份证，不应误报冲突
22. 编辑时改成他人已有身份证，应拦截
23. 批量导入时同批次内部重复
24. 批量导入时与库内存量数据重复
25. 并发新增同一身份证，是否会出现竞态写入

#### E. 身份信息与人员主数据一致性
26. 同身份证但姓名不同，如何处理（强拦截 / 警告）
27. 同身份证但性别不同，如何处理
28. 同身份证但出生日期解析不一致，如何处理
29. 同身份证但手机号不同，是否允许覆盖 / 合并 / 提示人工确认

#### F. 特殊人群 / 演示环境
30. 港澳台/护照等非大陆身份证件是否另走证件类型字段
31. 演示样例中使用的假证件号是否会被真实校验规则误杀
32. 测试环境若允许重复假数据，是否需要“演示模式豁免”

### 2.3 最少测试建议
如果 builder 下一步要补身份证字段，本轮至少要落：
- Service 层唯一性测试
- Controller 层错误提示测试
- 编辑场景“排除自身”测试
- 大小写 / 空格归一化测试
- 并发或数据库唯一索引保护测试

---

## 3. 省 / 市 / 区迁移后需要检查的页面 / 数据 / 演示路径

### 3.1 已接通的参与者链路
已确认 `participants` 相关链路已接入：
- `Participant` 实体：`province / city / county`
- `ParticipantService`：保存 `province / city / county`
- `DashboardController`：create/update 已接收 `province / city / county`
- `participants/index.html`：新增 / 编辑表单已接静态地区联动
- `ParticipantServiceTest`：已有省市县持久化测试

### 3.2 仍未完全接通或容易误解的链路
#### Events 页仍是“前端预留、后端未接通”
- `src/main/resources/templates/events/index.html`
  - 明写：`活动省份（待后端接通后生效）`
  - 明写：`活动城市（待后端接通后生效）`
  - 明写：`活动区县（待后端接通后生效）`
- 风险：演示时用户会以为活动地区已经可保存，但实际没有后端落库。

### 3.3 地区迁移后要检查的页面

#### P0 页面
1. `participants/index.html`
   - 新增人员：省→市→区联动是否正确
   - 编辑人员：已有值回填是否正确
   - 切换省份后，城市/区县是否被正确重置
   - 空值提交是否可接受
   - 列表卡片中的 `省 / 市 / 县` 展示是否正确

2. `events/index.html`
   - 若本轮把活动地区也接通，需检查：新增、编辑、列表摘要、持久化回显
   - 若本轮**没接通**，演示时要避免把这块当成功能卖点

#### P1 页面
3. `dashboard/index.html`
   - 若未来看板接入地区筛选/地区摘要，要确认省市区字段不会出现空值展示错位
   - 当前虽然没直接展示活动地区，但看板通常是演示入口，需确认不出现口径不一致

4. 与名单/物资/住宿的联动页
   - `allocations/index.html`
   - `materials/index.html`
   - 如果后续要按地区筛人、按地区导出、按地区准备接站或物资，这两页会成为联动影响面

### 3.4 数据层需要检查的点
1. 历史参与者数据中 `province/city/county` 为空时，页面是否稳定显示 `未填`
2. 历史备注里原本手写地区说明的数据，是否需要迁移脚本（当前还没有）
3. 若未来把 `county` 迁为 `district` 命名：
   - 实体字段
   - controller 参数
   - service form record
   - thymeleaf name/data-selected
   - JS 联动变量
   - 测试断言
   - SQL / migration
   都要一起改，不能只改页面名词

### 3.5 静态地区数据风险
- `src/main/resources/static/js/china-region-data.js` 是一份超大静态数据文件。
- 扫描中发现至少一处**疑似编码脏数据**：
  - `彭水苗族土家族自治���`
- 这类问题会导致：
  - 下拉项乱码
  - 选中值与保存值不一致
  - 演示时出现脏数据
- 建议：本轮回归时至少抽查若干省市区项，不要只测广东/北京两三个样例。

### 3.6 建议演示路径
1. 进入 `人员管理`
2. 新增一条带完整省/市/区的人员
3. 保存后在列表卡片确认展示
4. 再编辑为另一城市/区县，确认回填与联动重置正确
5. 刷新页面后再次确认数据仍在
6. 如果活动地区尚未打通，**不要现场演示 events 页的地区输入位**

---

## 4. “完成这一轮 Beta 最少要验什么”的回归清单

以下是给 orchestrator 的最小可交付回归集合；不是全量，而是 Beta 收口最低线。

### 4.1 P0：必须现场稳定

#### A. 关键页面能打开且核心流程可走通
- `/dashboard`
- `/events`
- `/participants`
- `/rooms`
- `/allocations`
- `/materials`

#### B. 人员主流程
- 新增人员成功
- 编辑人员成功
- 删除人员成功
- 入住开始日期晚于结束日期时能拦截
- 省/市/区新增、编辑、回填正常

#### C. 房间与住宿分配主流程
- 新增房间成功
- 编辑房间成功
- 房间床位初始化正常
- 自动分配成功
- 人工分配成功
- 取消分配成功
- 已取消分配不会继续占用床位统计

#### D. 看板数字口径不崩
- 活动数 / 人员数 / 房间数 / 已分配床位数显示正确
- 待分配床位数在新增人员/分配后变化正确
- 进行中活动摘要不包含草稿活动
- 床位为 0 时文案正确

#### E. 物资统计主流程
- 新增物资定义成功
- 编辑物资定义成功
- 删除物资定义成功
- 活动汇总会随定义刷新
- 首页看板物资摘要与物资页口径一致

### 4.2 P1：Beta 前最好补齐

#### A. UI 中文化一致性
- 房间页不再出现 `CATEGORY_A / MALE_ONLY`
- 物资页不再出现 `PARTICIPANT_CATEGORY / ROOM_CATEGORY / ROOM / CATEGORY_A`
- Dashboard 不再出现 `Reception dashboard`
- 活动状态若有对外展示，统一走中文 label

#### B. 地区链路完整性
- 参与者地区数据跨刷新、跨编辑稳定
- 区域切换时不会残留旧 city/county
- 静态地区库无明显乱码项
- events 页如果本轮不接通，文案要避免误导

#### C. 测试覆盖补强
- `rooms` / `materials` 的中文枚举展示测试
- 参与者地区联动回显测试（controller/content 级）
- 物资页 targetType/targetCode 展示测试

### 4.3 P2：可顺带优化，但不应阻塞 Beta
- 把参与者页性别/类别的手工三元表达式改成统一 label 方法
- 统一所有 enum 的展示出口，避免各页各写一套
- 后续若引入身份证字段，先把唯一性规则写清楚再上实现

---

## 5. 明显漏项 / 建议

### 5.1 Event 地区字段存在“假接通感”
`events/index.html` 已给出省/市/区输入位，但文案明确写着“待后端接通后生效”。

建议：
- 要么本轮把 event 地区真正接通；
- 要么 Beta 演示里明确说明“活动地区暂未纳入主数据”；
- 最差情况是：页面上能填，但保存后实际无效，演示会非常伤信任。

### 5.2 统一 enum 中文展示层
当前各页对枚举的处理不一致：
- 有的页用 `status.label`
- 有的页直接输出 enum 原值
- 有的页用模板三元表达式硬编码

建议：
- `ParticipantCategory / RoomGenderPolicy / MaterialTargetType / EventStatus` 统一提供 label；
- 模板只渲染 label，不再直接渲染 enum 原值。

### 5.3 地区静态数据建议做一次“脏项抽检”
`china-region-data.js` 体积很大，人工不可能全验；至少建议抽检：
- 直辖市
- 广东 / 山东 / 重庆 / 新疆 等结构复杂地区
- 含自治州 / 自治县 / 市辖区 / 县 两层结构的地区

---

## 6. Review 结论（按优先级）

### P0
1. **房间页、物资页仍有明显英文枚举直出，Beta 演示时高概率直接暴露。**
2. **活动页地区输入仍未后端接通，存在“能填但不生效”的演示风险。**

### P1
1. **Dashboard 仍残留英文文案 `Reception dashboard`，且状态展示口径存在继续漏出英文 enum 的风险。**
2. **地区静态数据文件存在疑似编码脏项，需做抽样回归，避免下拉乱码。**

### P2
1. **参与者页枚举中文目前靠模板硬编码判断，后续维护成本高，建议统一 label 出口。**
2. **身份证号冲突规则尚未见正式落地，下一轮若要补此能力，应先把唯一性口径和测试矩阵定清楚。**
