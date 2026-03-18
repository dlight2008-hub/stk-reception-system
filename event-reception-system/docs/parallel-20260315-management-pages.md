Done
- 统一重做了 `events/index.html`、`participants/index.html`、`rooms/index.html` 三个管理页的页头层级、hero 概览、录入区、说明区、空状态和列表卡片结构。
- 三个页面都收敛到同一套交互节奏：顶部总览 hero → 中部录入/说明双栏 → 底部列表卡片维护。
- `rooms/index.html` 重点增强了房间卡片的信息表达：把活动归属、房间类别、性别策略、容量、已配置床位数拆成清晰摘要；把床位列表和“未配置床位”空状态单独拉出来，便于判断库存是否完整。
- 全程只复用现有 CSS class，没有修改 `app.css`。

Not done
- 没有新增任何 CSS 样式，因为现有 class 已足够支撑这轮统一。
- 没有修复 `bash mvnw -q test` 里暴露的 allocation service 失败，因为失败点不在本次允许修改的三个模板文件范围内。

Evidence
- 已修改文件：
  - `src/main/resources/templates/events/index.html`
  - `src/main/resources/templates/participants/index.html`
  - `src/main/resources/templates/rooms/index.html`
- 验证执行：在项目根目录运行 `bash mvnw -q test`
- 验证结果：失败，失败用例为 `AllocationServiceTest.loadPage_shouldBuildSummaryAndCandidateStatusForAllocationView`，日志显示断言落在 `AutoAssignCandidate` 结果匹配，与本次模板改动范围无直接关系。
- rooms 页现在明确展示：
  - 房间所属活动
  - 房间类别
  - 性别策略
  - 容量
  - 已配置床位数
  - 床位列表 / 未配置床位空状态
  - 重建床位与删除操作

Remaining risks
- 本轮没有跑浏览器级人工回归，所以页面视觉统一性目前主要基于模板结构和现有 CSS 语义判断，仍建议主线收口时再做一次实际页面点检。
- `rooms/index.html` 的“已配置床位数”依赖 `bedMap[room.id]` 提供列表；若后端在极端情况下返回 `null` 或异常结构，前端虽有空态兜底，但仍建议结合真实数据再看一次。
- 当前项目 test 基线本身存在 `AllocationServiceTest` 失败，后续若要给出“整体回归通过”的结论，需要先单独处理那条非模板问题。