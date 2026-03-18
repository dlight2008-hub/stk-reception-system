# 接待网站 Beta 回归矩阵（2026-03-14）

## 使用方式
- `Result` 填：PASS / FAIL / BLOCKED
- `Evidence` 填：截图、日志、URL、命令输出、关键页面文案
- 本表优先服务本轮 Beta 收口，不另起分散 checklist

| Area | Case | Expected | Result | Evidence | Notes |
|---|---|---|---|---|---|
| Dashboard | 打开 `/` | HTTP 200，出现“今日看板”“进行中活动”“待分配床位”等新版看板文案 | PASS | `http://119.29.246.36/` 当前返回 200；页面可读到新版首页看板文案 | 已核验 |
| Dashboard | 焦点活动显示 | 焦点活动名称、日期、摘要、CTA 正常 | TODO |  |  |
| Dashboard | 进行中活动总览筛选 | 仅展示符合业务口径的活动，不误带 `DRAFT` | TODO |  | 当前实页疑似误带 `DRAFT` |
| Dashboard | 0 床位文案 | 不出现“已满配”误导；应显示未配置/暂无资源 | TODO |  | 当前实页疑似文案错误 |
| Events | 新建活动 | 新建成功并回显在列表 | TODO |  |  |
| Events | 编辑活动 | 修改后回显正确 | TODO |  |  |
| Events | 删除活动 | 无依赖活动可删；有依赖时给合理提示 | TODO |  |  |
| Participants | 新建人员 | 新建成功并显示入住天数 | TODO |  |  |
| Participants | 编辑人员 | 活动/类别/日期保存正确 | TODO |  |  |
| Participants | 删除人员 | 删除成功，列表同步更新 | TODO |  |  |
| Rooms | 新建房间 | 创建成功并初始化床位 | TODO |  |  |
| Rooms | 修改容量 | 容量更新后可重建床位 | TODO |  |  |
| Rooms | 重建床位 | 按当前容量重建成功 | TODO |  |  |
| Rooms | 删除房间 | 无分配记录可删除 | TODO |  |  |
| Allocations | 手动分配 | 可成功分配到床位 | TODO |  |  |
| Allocations | 自动分配 | 规则满足时可自动分配 | TODO |  |  |
| Allocations | 取消分配 | 取消后 summary / 房间视图同步变化 | TODO |  |  |
| Allocations | 状态列 | “可自动分配 / 需人工处理”显示正确 | TODO |  |  |
| Materials | 新增定义 | 创建成功并进入定义列表 | TODO |  |  |
| Materials | 编辑定义 | 更新成功并影响统计 | TODO |  |  |
| Materials | 删除定义 | 删除成功并同步影响统计 | TODO |  |  |
| Materials | 活动汇总 | 人员基数 / 房间基数 / 总量显示正常 | TODO |  |  |
| Deployment | 本地测试 | `bash mvnw -q test` 通过 | PASS | 本地已通过 | 已核验 |
| Deployment | 本地打包 | `bash mvnw -q package -DskipTests` 通过 | PASS | 本地已通过 | 已核验 |
| Deployment | 外网入口 | `http://119.29.246.36/` 可访问 | PASS | 当前 HTTP 200 | 已核验 |
| Deployment | 服务维护口径 | 启停口径统一，不再混用 `nohup` / `systemd` | TODO |  | 现有已知风险 |
| Deployment | 日志口径 | 排障入口统一，值班不误判 | TODO |  | 现有已知风险 |

## 已知优先缺口
1. `DRAFT` 活动疑似混入“进行中活动总览”
2. `0 床位` 文案疑似错误
3. 服务当前“可访问”不等于“可维护”，仍需收 systemd / nohup 双入口问题
4. HTTPS / 正式入口是否纳入本轮，需要 main 明确口径
