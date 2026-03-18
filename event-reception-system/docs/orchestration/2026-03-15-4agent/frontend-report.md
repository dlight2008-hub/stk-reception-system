# A3 Frontend 改造报告（2026-03-15）

## 1. 先盘点的现有模板结构
当前前端页面主要集中在：

- `src/main/resources/templates/events/index.html`：活动管理页
- `src/main/resources/templates/participants/index.html`：人员管理页
- `src/main/resources/templates/allocations/index.html`：住宿分配页
- `src/main/resources/templates/materials/index.html`：物资统计页
- `src/main/resources/templates/rooms/index.html`：房间管理页
- `src/main/resources/templates/dashboard/index.html`：首页看板（本轮未主动改，git status 显示该文件已有其他线改动）

后端字段现状只做了只读确认，未深改 Java：

- `EventActivity` 当前只有：`code/name/status/startDate/endDate/description`
- `Participant` 当前已有：`province/city/county`，但本轮前端按新口径不再继续在人员页录入
- `Participant` 当前**没有** `idCard`
- `EventActivity` 当前**没有** `province/city/county`
- `DashboardController` 的 `/events` 与 `/participants` 提交参数也尚未接通“活动地区”“身份证号”正式保存逻辑

结论：
- 人员页“移除地区录入”可以直接前端完成；
- 活动页承接省/市/区、人员页身份证号，只能先做**前端占位与文案收口**，等待 backend 线补字段后接通；
- 为避免与 backend 线抢 Java，本轮改动集中在模板层。

## 2. 本轮已完成改动

### 2.1 活动页承接省/市/区字段（前端先预留）
改动文件：`src/main/resources/templates/events/index.html`

已做：
- 新建活动表单新增：
  - `province`
  - `city`
  - `county`
- 编辑活动表单同样新增上述 3 个输入位
- 活动列表卡片中新增“活动地区”展示位
- 增加提示文案：当前前端已预留，后端字段接通前可先把地区说明写入备注
- 页面上残留英文 `Events`、`Events workspace` 已改为中文口径

当前状态：
- **UI 已承接**
- **保存/回显仍依赖后端字段与控制器参数接通**

### 2.2 人员页移除省/市/区录入区域，改为展示所属活动地区或相关提示
改动文件：`src/main/resources/templates/participants/index.html`

已做：
- 新增人员表单移除省 / 市 / 区三级联动输入
- 编辑人员表单移除省 / 市 / 区三级联动输入
- 删除页面底部原有地区联动脚本引用与初始化逻辑
- 人员卡片摘要区改为展示：
  - `所属活动地区：待活动页地区字段接通后展示`
- 操作说明与录入建议改为“地区跟活动走”的新口径

当前状态：
- **前端录入口已完成迁移**
- **真实地区展示仍依赖活动实体补地区字段**

### 2.3 人员页新增身份证号输入/展示位（前端先预留）
改动文件：`src/main/resources/templates/participants/index.html`

已做：
- 新增人员表单新增 `idCard` 输入位
- 编辑人员表单新增 `idCard` 输入位
- 列表卡片新增“身份证号”展示位
- 录入建议明确注明：待后端接通后可用于去重与跨活动冲突校验

当前状态：
- **UI 已有输入/展示位**
- **后端尚未保存，也无法回显真实值**

### 2.4 残留英文继续收口为中文
改动文件：
- `src/main/resources/templates/events/index.html`
- `src/main/resources/templates/participants/index.html`
- `src/main/resources/templates/allocations/index.html`
- `src/main/resources/templates/materials/index.html`
- `src/main/resources/templates/rooms/index.html`

已做收口示例：
- `Events` -> `活动主数据`
- `Events workspace` -> `活动工作台`
- `Allocation center` -> `分配中心`
- `Allocation overview` -> `分配总览`
- `Materials overview` -> `物资总览`
- `Materials command board` -> `物资指挥台`
- `Rooms` -> `房间资源`
- `Rooms workspace` -> `房间工作台`
- `PARTICIPANT_CATEGORY / ROOM_CATEGORY / ROOM` 在物资页改成中文说明口径
- `CATEGORY_A / CATEGORY_B` 在物资页汇总和定义展示改成 `甲类 / 乙类`
- 分配页床位占用摘要中的 `MALE/FEMALE`、`CATEGORY_A/CATEGORY_B` 改为中文展示

## 3. 本轮实际改动文件
仅列我这条 frontend 线直接改动的模板文件：

- `src/main/resources/templates/events/index.html`
- `src/main/resources/templates/participants/index.html`
- `src/main/resources/templates/allocations/index.html`
- `src/main/resources/templates/materials/index.html`
- `src/main/resources/templates/rooms/index.html`

说明：
- `dashboard/index.html` 在工作树里也显示已修改，但不是我本轮主动改动对象，避免和其他线冲突，没有去碰它。
- 本轮没有新增必须的 static 资源；同时把人员页原先对 `china-region-data.js` 的依赖移除了，避免页面还保留旧地区录入口径。

## 4. 页面验证方法

### 4.1 活动页验证
进入 `/events`：
- 查看“新建活动”表单是否出现：活动省份 / 活动城市 / 活动区县输入位
- 新建后再看活动列表卡片，是否出现“活动地区：前端已预留，待后端字段接通”提示
- 编辑区是否同样有 3 个地区输入位
- 页面顶部英文是否已收口为中文

### 4.2 人员页验证
进入 `/participants`：
- 确认新增人员表单中已**没有**省 / 市 / 区输入区域
- 确认表单中新增了“身份证号（待后端接通后生效）”输入位
- 确认列表卡片与底部操作区中出现：
  - 所属活动地区
  - 身份证号
- 确认相关说明文案已改成“地区跟活动走”

### 4.3 住宿分配页验证
进入 `/allocations`：
- 页面眉标、概览文案是否已中文化
- 已入住床位摘要里的性别/类别是否显示为 `男/女`、`甲类/乙类`

### 4.4 物资页验证
进入 `/materials`：
- 页面眉标与 hero 文案是否已中文化
- “适用对象”下拉是否显示 `人员类别 / 房间类别 / 具体房间`
- 物资定义列表里是否不再直接暴露 `PARTICIPANT_CATEGORY`、`CATEGORY_A` 等英文值
- 活动级汇总中的类别标签是否显示为 `甲类 / 乙类`

### 4.5 房间页验证
进入 `/rooms`：
- 页面眉标是否改成中文
- hero 区英文残留是否清理为中文

## 5. 未完成依赖 / 阻塞点

### 5.1 活动地区字段尚未后端落库
依赖点：
- `EventActivity` 需新增活动地区字段（建议与现有口径统一：`province/city/county` 或 backend 线定的新命名）
- `/events` 新建 / 更新控制器参数需接通上述字段
- `EventService.EventForm` 与保存逻辑需同步扩展
- 数据库表结构需补字段

影响：
- 当前活动页只能先做前端输入位与展示位占位，不能真正保存/回显地区

### 5.2 人员身份证号字段尚未后端落库
依赖点：
- `Participant` 需新增 `idCard`
- `/participants` 新建 / 更新控制器参数需接通 `idCard`
- `ParticipantService.ParticipantForm` 与保存逻辑需同步扩展
- 数据库表结构需补字段

影响：
- 当前人员页身份证号只能先展示占位，不能真实保存/回显

### 5.3 人员页“所属活动地区”展示依赖活动实体地区字段
依赖点：
- 先完成 5.1
- 前端后续再把 `participant.event.xxx` 的真实地区值接回列表摘要即可

### 5.4 构建回归存在现有测试/实体不一致问题
我执行了：
- `bash ./mvnw -q package -DskipTests`

结果：失败，但失败原因不是本轮模板改动本身，而是当前分支已有 **Participant 测试代码与实体/表单签名不一致**，报错集中在：
- `src/test/java/com/example/eventreception/service/ParticipantServiceTest.java`
- 期望 `ParticipantForm` 仍是旧参数数量
- 同时测试访问的 `getProvince/getCity/getCounty` 与当前实体状态不一致

这说明当前工作树里 backend/test 线本身还没完全收口；前端模板改动不触发 Java 编译，但整包回归暂时被这处已有不一致挡住。

## 6. 给主控/后端线的接续建议
- backend 线补完活动地区字段后，我这边活动页模板可直接吃到参数，不需要再大改结构
- backend 线补完 `Participant.idCard` 后，人员页模板已有现成输入/展示位，只需把真实值绑定回来
- backend 线确认最终字段命名如果不是 `province/city/county`，前端模板可再做一次很小的命名对齐

## 7. 总结
本轮 A3 frontend 线已经完成：
- 活动页地区字段**前端承接位**
- 人员页移除地区录入并改为“跟活动走”的口径
- 人员页身份证号**前端承接位**
- 活动页 / 人员页 / 分配页 / 物资页 / 房间页多处英文继续中文化收口

同时严格避开了深改 Java 后端逻辑；未能真正落库/回显的部分，已在页面里用最小冲突写法做了占位，并在本报告中明确标出依赖。