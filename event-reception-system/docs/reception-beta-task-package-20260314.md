# 接待网站任务包（第 1-3 轮）

## 0. 当前基线（已核验）
- 项目目录：`/home/jerry/.openclaw/workspace/projects/event-reception-system/event-reception-system`
- 当前分支：`beta/20260313-post-alpha`
- 当前工作树：有 13 个已修改文件 + 1 个新增文档（`docs/beta-qa-release-checklist-20260313.md`）
- 本地验证：
  - `bash mvnw -q test` ✅ 通过（2026-03-14 23:08 Sydney）
  - `bash mvnw -q package -DskipTests` ✅ 通过（2026-03-14 23:09 Sydney）
- 外网验证：`http://119.29.246.36/` 当前返回 `HTTP 200`，且已能读到新版首页看板文案

---

## 第 1 轮：统一改动清单（群里修改意见 + 私聊指令合并版）

> 当前可从本地 repo diff、现有 QA 文档、已上线 Beta 页面、历史执行记录中确认到的统一清单如下。若群里后续还有新口头意见，再增量补到这份清单，不另起炉灶。

### A. 首页看板（优先级 P0）
**已落地改动**
1. 首页从“普通统计页”升级为“指挥看板”风格：新增 hero 区、焦点活动、KPI、快捷入口。
2. 新增“进行中活动总览”，把活动、房间、床位、待分配、占用率、物资摘要放在一屏里。
3. 首页直接联动物资摘要，不再要求频繁跳页看统计。
4. 后端新增 dashboard 聚合逻辑：
   - 活动级 participant/room/bed/assignment 汇总
   - focus event 选择逻辑
   - occupancy / pending / available 指标
   - material summary map 联动

**涉及文件**
- `src/main/resources/templates/dashboard/index.html`
- `src/main/java/com/example/eventreception/controller/DashboardController.java`
- `src/main/java/com/example/eventreception/service/DashboardService.java`
- `src/main/java/com/example/eventreception/service/MaterialService.java`
- `src/main/java/com/example/eventreception/repository/MaterialStatSnapshotRepository.java`

**当前需要继续收口的点**
- 实页检查发现：`DRAFT` 状态但日期命中的活动，当前也会被算进“进行中活动总览”；需确认是否应只展示 `PUBLISHED/IN_PROGRESS`。
- 实页检查发现：当某活动 `0 床位 / 0 已占用` 时，提示语可能落到“当前床位已满配”，文案逻辑不准确，需要修正为“尚未配置床位”或“暂无住宿资源”。
- 首页“当前焦点活动”的选择规则可再确认：现在是按待分配优先、再按占用率排序，是否符合业务预期。

### B. 住宿分配中心（优先级 P0）
**已落地改动**
1. 页面升级为“分配中心”视图，增加总览卡、待分配/可自动分配/需人工处理/空余床位等指标。
2. 手动分配与自动分配区域拆开，补充操作说明和风险提示。
3. 待分配列表增加“状态”列，明确区分“可自动分配 / 需人工处理”。
4. 房间 / 床位视图增加房间占用状态（空房 / 部分入住 / 已满）。
5. 自动分配建议更偏向“优先补齐部分入住房间，减少碎片空床”。
6. 增加 AllocationSummary 聚合对象与相关测试补强。

**涉及文件**
- `src/main/resources/templates/allocations/index.html`
- `src/main/java/com/example/eventreception/service/AllocationService.java`
- `src/test/java/com/example/eventreception/service/AllocationServiceTest.java`

**当前需要继续收口的点**
- 需回归验证：手动分配 / 自动分配 / 取消分配 3 条主链路是否都与新 summary 视图一致。
- 需确认“需人工处理”的 note 是否足够清晰，是否要给出更具体原因（性别、类别、活动、时间冲突）。
- 需确认房间占用状态文案是否要在房间管理页同步体现，避免用户跨页认知不一致。

### C. 物资管理 / 统计（优先级 P0）
**已落地改动**
1. 页面升级为“物资准备看板”，增强活动级汇总可读性。
2. 物资定义列表改为卡片式维护，编辑/保存/删除更集中。
3. 按活动展示人员基数、房间基数、汇总条目，并对空状态做了单独处理。
4. 首页看板已可直接读取物资摘要（total snapshot 的前 3 条）。

**涉及文件**
- `src/main/resources/templates/materials/index.html`
- `src/main/java/com/example/eventreception/service/MaterialService.java`
- `src/main/java/com/example/eventreception/repository/MaterialStatSnapshotRepository.java`

**当前需要继续收口的点**
- 需确认 snapshot 数据是否总是最新，是否要在页面上标“统计更新时间”。
- 需确认空活动 / 无定义活动在首页和物资页的文案是否一致。

### D. 活动 / 人员 / 房间管理（优先级 P1）
**已落地改动**
1. `events`、`participants`、`rooms` 三页统一改成卡片式维护风格。
2. 顶部导航、标题、副标题、空状态、按钮层级做了统一。
3. 房间页将“编辑 + 床位列表 + 重建床位 + 删除”聚合到同一卡片。

**涉及文件**
- `src/main/resources/templates/events/index.html`
- `src/main/resources/templates/participants/index.html`
- `src/main/resources/templates/rooms/index.html`
- `src/main/resources/static/css/app.css`

**当前需要继续收口的点**
- 需通验三页的表单保存、删除确认、空状态、窄屏/长文本显示是否稳定。
- 需确认全站样式统一后，没有把旧页面按钮/表格/表单的可用性打坏。

### E. 样式系统 / 页面统一性（优先级 P1）
**已落地改动**
- `src/main/resources/static/css/app.css` 大幅扩展，统一了 hero、tabs、metric-card、item-card、empty-state、tag、status-pill 等样式组件。

**当前需要继续收口的点**
- 需做一轮视觉回归：按钮、表格、Tag、空状态、长列表、表单对齐、颜色一致性。
- 需确认各页在低分辨率下是否溢出、错行、遮挡。

### F. Beta 部署 / 运维口径（优先级 P0）
**已知文档与风险**
- 现有运维/验收说明：`docs/beta-qa-release-checklist-20260313.md`
- 当前已知风险：
  1. `systemd` 与手工 `nohup java -jar` 混用风险
  2. 日志入口分散（`journalctl` + `app.out/app.err`）
  3. HTTPS / 正式入口仍未完全收口
  4. `ddl-auto=update` 仍偏演示态

---

## 第 2 轮：按 4070 14B / 4070 OpenAI / 2070 7B 拆分施工任务

> 口径：4070 14B 负责主施工；4070 OpenAI 负责复杂判断、关键逻辑与评审；2070 7B 负责轻量补位、文档整理、回归清单和证据收集。

### 2.1 4070 14B（主施工）
**目标**：把当前 dirty tree 里的页面改动收口为可提交状态，并修掉能直接看出来的交互/文案问题。

**任务包**
1. 首页看板收口
   - 修正“进行中活动总览”筛选口径（优先排除 `DRAFT`）
   - 修正 `0 床位` 场景下的错误提示文案
   - 检查焦点活动摘要、物资摘要、CTA 按钮文案是否一致
2. 住宿分配页收口
   - 逐项验证 summary / table / room blocks 的数据一致性
   - 统一“可自动分配 / 需人工处理”的文案与颜色语义
   - 若 note 过于泛化，则补具体原因
3. 三个管理页收口
   - events / participants / rooms 页样式与按钮层级统一
   - 清理细碎样式问题（空状态、按钮、badge、表格/卡片间距）
4. CSS 收尾
   - 统一 spacing / 色阶 / 组件复用，避免继续散落补丁式样式

**交付证据**
- 提交后 `git diff --stat` 明显收敛
- 给出变更文件清单
- 页面截图或至少关键页面 HTML/文本证据

### 2.2 4070 OpenAI（攻坚 / 审查 / 关键判断）
**目标**：处理 14B 不适合拍板的逻辑口径、边界情况和回归判断。

**任务包**
1. 审查 dashboard / allocation / material 三条聚合链路的业务口径
   - ongoing event 是否该排除 `DRAFT`
   - focus event 的优先规则是否合理
   - `0 床位` / `0 人员` / `0 物资定义` 等边界场景文案是否正确
2. 审查 Beta 运维口径
   - 是否必须先收掉 `nohup` / `systemd` 双入口风险，才能宣称“Beta 可维护”
   - 对外状态话术分层：已上传 / 已启动 / 已公网可访问 / 可维护
3. 对当前 dirty tree 做一轮 review
   - 看是否存在逻辑回归、测试缺口、N+1 / 全表扫风险、空指针风险
   - 给出必须修 / 可后置的明确清单

**交付证据**
- 一份审查结论（必须修 / 建议修 / 可后置）
- 至少指出一轮具体代码或逻辑风险，不要只给泛评语

### 2.3 2070 7B（轻量补位）
**目标**：不抢主施工，但把文档、回归表、证据整理和轻量文案补齐。

**任务包**
1. 把本文件继续维护成单一任务包，不另开分散 todo
2. 整理回归矩阵
   - 页面
   - 操作
   - 预期结果
   - 当前结果
   - 证据
3. 整理部署状态口径
   - 本地 test/package
   - 外网 `HTTP 200`
   - 已知运维风险
4. 如 4070 回包不足，补整理文件级 diff 摘要和待验项

**交付证据**
- 一份可直接发给 main / 用户的回归表
- 一份简短的部署状态口径

---

## 第 3 轮：Beta 回归与收口标准

## 3.1 功能回归清单

### 首页 / 看板
- [ ] `/` 或 `/dashboard` 打开成功
- [ ] 焦点活动显示正确
- [ ] KPI 数字与实际数据一致
- [ ] “进行中活动总览”不误展示不该展示的活动
- [ ] 物资摘要能正常联动展示

### 活动管理
- [ ] 新建活动
- [ ] 编辑活动
- [ ] 删除无依赖活动
- [ ] 状态、时间、描述保存后正常回显

### 人员管理
- [ ] 新建人员
- [ ] 编辑人员
- [ ] 删除人员
- [ ] 入住天数显示正确
- [ ] 日期边界校验正常

### 房间管理
- [ ] 新建房间并生成床位
- [ ] 修改房间容量
- [ ] 重建床位
- [ ] 删除无分配记录房间
- [ ] 房间卡片中的床位列表、容量、类别、性别策略显示正确

### 住宿分配
- [ ] 手动分配成功
- [ ] 自动分配成功
- [ ] 取消分配成功
- [ ] summary 指标与列表一致
- [ ] “需人工处理”名单与原因可理解
- [ ] 房间 / 床位视图与分配记录一致

### 物资管理 / 统计
- [ ] 新增物资定义
- [ ] 编辑物资定义
- [ ] 删除物资定义
- [ ] 人员基数汇总正常
- [ ] 房间基数汇总正常
- [ ] 总量汇总正常
- [ ] 首页物资摘要与物资页统计口径一致

## 3.2 发布 / 收口门槛

### 代码门槛
- [x] `bash mvnw -q test`
- [x] `bash mvnw -q package -DskipTests`
- [ ] dirty tree 收口（至少分清“待提交业务改动”与“仅文档/临时文件”）
- [ ] 关键改动给出提交说明或 handoff 说明

### 线上门槛
- [x] 外网首页可访问（`http://119.29.246.36/` 返回 200）
- [ ] 关键页面可访问且功能主链路可走通
- [ ] 服务启停口径统一（优先收为 systemd 单入口）
- [ ] 日志入口统一，避免值班误判
- [ ] HTTPS / 正式入口是否纳入本轮，由 main 明确拍板

### 口径门槛
**只有全部满足，才可说“Beta 收口完成”**：
1. 本地测试通过
2. 关键页面回归通过
3. 外网可访问
4. 服务可维护（不是仅“页面恰好能打开”）
5. 已知高优先级风险已标清“已修 / 后置 / 待拍板”

---

## 当前我方判断（2026-03-14 23:10 Sydney）
- 第 1 轮：已形成统一改动清单 ✅
- 第 2 轮：已完成拆分派工口径 ✅
- 第 3 轮：已形成 Beta 回归与收口标准 ✅
- 但这三轮目前还是**任务包与标准已建好**，不是“4070 已全部施工完成”。
- 下一步应直接进入：
  1. 按第 2 轮让 4070 主施工与审查收口
  2. 按第 3 轮跑回归
  3. 收敛 dirty tree 与上线口径
