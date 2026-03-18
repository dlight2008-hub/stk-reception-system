Done
- 收口 allocations 页：新增页级 summary，统一“待分配 / 可自动分配 / 需人工处理 / 空床 / 有效分配”口径；手动分配与自动分配区块根据真实数据展示空状态、停用态和提示文案。
- 收口 allocations 数据表达：房间块改为输出中文性别策略（男房/女房）、占用状态（空房/部分入住/已满）、占用明细文案；自动建议区块的状态文案与自动分配按钮逻辑保持一致。
- 收口 materials 页：将“活动级物资汇总”限定为已配置物资定义的活动，并补充“未配置活动”提示；首页联动口径改为与本页一致，按“已配置定义的活动”输出摘要。
- materials 页补充空状态与说明：定义为空、活动汇总为空、未配置活动列表、首页联动说明都已补齐。
- 仅在 app.css 做了节制补充：增加 disabled 按钮样式，复用现有样式系统。
- 更新 AllocationServiceTest 以覆盖新的 allocations 展示口径（男房、占用明细、自动建议说明）。

Not done
- 没有新增 MaterialService 的专门单测；本次通过全项目编译与 Spring Boot 测试上下文验证 materials 相关改动未破坏构建，但缺少更细粒度的物资服务断言。

Evidence
- 已修改文件：
  - src/main/resources/templates/allocations/index.html
  - src/main/java/com/example/eventreception/service/AllocationService.java
  - src/test/java/com/example/eventreception/service/AllocationServiceTest.java
  - src/main/resources/templates/materials/index.html
  - src/main/java/com/example/eventreception/service/MaterialService.java
  - src/main/resources/static/css/app.css
- 验证命令：
  - `bash ./mvnw -q -Dtest=AllocationServiceTest test` ✅
  - `bash ./mvnw -q -DskipTests package` ✅
- 关键可验证结果：
  - allocations 自动建议状态现在直接输出“可自动分配 / 需人工处理”，并与自动分配按钮停用逻辑绑定。
  - 房间状态现在输出“空房 / 部分入住 / 已满”及“已入住 X 床，仍有 Y 个床位可补位”等明细。
  - materials 首页联动口径改为 `definitionCount > 0` 的活动，与本页“活动级物资汇总”一致。

Remaining risks
- materials 新增字段依赖模板直接访问 `MaterialPageView` 新 record 字段；当前已通过打包验证，但若后续 controller / template 再变动，需一起维护字段名。
- allocations 仍沿用现有床位冲突判定（按日期重叠判断）；如果后续业务要支持更复杂的跨天交接规则，需要单独调整服务与测试。
- materials 现在在 loadPage() 内调用 loadSummariesForDashboard() 以拿首页联动数量，数据量很大时会有一次额外查询成本；当前项目体量下可接受。