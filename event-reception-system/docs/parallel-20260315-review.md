# parallel-20260315 review

## Critical

- 暂未发现足以归为 P0 的问题。

## Important

- [P1][DashboardService.java] 首页看板把 **所有住宿记录** 都当成“已占用床位”统计，包含已取消记录，导致首页核心数字失真。证据点：`src/main/java/com/example/eventreception/service/DashboardService.java:82-103` 直接使用 `findAllByOrderBy...()` 的全量 `assignments`，随后用 `assignments.size()` 计算 `assignedBeds / pendingAssignments / availableBeds / occupancyRate`；`145-156` 的活动级 summary 也同样使用 `assignedBedCountByEvent` 全量计数，没有过滤 `CANCELLED`。风险：
  - 已取消分配仍会被算进“已分配床位”；
  - “待分配床位”人数会被低估，甚至被算成 0；
  - “可用床位”会被低估；
  - “整体占用率 / 活动占用率”会虚高；
  - 首页文案 `src/main/resources/templates/dashboard/index.html:118-119` 还明确写了“剩余可用床位 = 总床位 - 已分配床位”，会进一步误导运营判断。

- [P1][DashboardService.java] 焦点活动排序逻辑写反了，首页 hero 很可能优先展示 **压力最小** 的活动，而不是最该处理的活动。证据点：`src/main/java/com/example/eventreception/service/DashboardService.java:105-112`：
  ```java
  .sorted(Comparator.comparing(EventActivitySummary::pendingAssignments).reversed()
          .thenComparing(EventActivitySummary::occupancyRate).reversed()
          .thenComparing(EventActivitySummary::startDate))
  ```
  第二个 `reversed()` 会把前面已经构造好的 comparator 一起翻转，不只是把 `occupancyRate` 改成降序。结果等价于把 `pendingAssignments` 也反转回升序，`findFirst()` 会优先拿到待分配更少的活动。风险：首页“当前焦点活动”“建议优先清住宿”等引导会指错对象，现场排班容易先处理错活动。

- [P1][测试缺口] 新增了首页核心聚合与焦点活动选择逻辑，但现有测试没有覆盖最容易出错的两个场景：
  1. 已取消分配不应计入首页/活动占用；
  2. 多个进行中活动并存时，应优先选 `pendingAssignments` 更高的活动作为 `focusEvent`。
  证据点：`src/test/java/com/example/eventreception/DashboardControllerContentTests.java` 当前只覆盖“草稿活动不出现在 ongoing”与“零床位提示文案”；没有任何 case 验证取消记录过滤和焦点活动排序。`src/test/java/com/example/eventreception/service/AllocationServiceTest.java` 主要覆盖 allocation 页，不覆盖 DashboardService 新聚合逻辑。

## Nice-to-have

- [UI consistency] 本轮改版后的导航高亮整体更统一，但 `src/main/resources/templates/allocations/index.html:18-23` 的顶部导航缺少“活动管理 / 物资统计”，而 events/participants/rooms/materials/dashboard 页面都已提供较完整入口。不是阻塞问题，但会造成跨页体验不一致。

- [文案准确性] `src/main/resources/templates/dashboard/index.html:57-59` 的“待分配床位”从实际数据看更像“待分配人员/待落床人数”。如果后续继续保留当前指标，建议文案与实体对齐，避免被理解成“还缺多少张床”。

## Evidence

- 读取并审查了 dirty tree 重点文件：
  - `src/main/java/com/example/eventreception/service/DashboardService.java`
  - `src/main/resources/templates/dashboard/index.html`
  - `src/main/java/com/example/eventreception/service/AllocationService.java`
  - `src/main/resources/templates/allocations/index.html`
  - `src/main/java/com/example/eventreception/service/MaterialService.java`
  - `src/main/resources/templates/materials/index.html`
  - `src/main/resources/templates/events/index.html`
  - `src/main/resources/templates/participants/index.html`
  - `src/main/resources/templates/rooms/index.html`
  - `src/main/resources/static/css/app.css`

- 额外查看了与本次改动直接相关的支持文件：
  - `src/main/java/com/example/eventreception/controller/DashboardController.java`
  - `src/main/java/com/example/eventreception/repository/MaterialStatSnapshotRepository.java`
  - `src/test/java/com/example/eventreception/service/AllocationServiceTest.java`
  - `src/test/java/com/example/eventreception/DashboardControllerContentTests.java`

- 运行测试取证：
  ```bash
  sh ./mvnw -q -Dtest=AllocationServiceTest,DashboardControllerContentTests test
  ```
  结果：通过（exit code 0）。这说明当前回归测试未能拦住上述 Dashboard 聚合/排序问题，属于明显测试覆盖缺口，而不是“已有测试失败但未修”。
