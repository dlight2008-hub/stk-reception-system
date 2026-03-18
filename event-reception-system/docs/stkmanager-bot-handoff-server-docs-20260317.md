# 给 stkmanager_bot 的说明版：开发文档上传与服务器目录规则（2026-03-17）

## 一、目标
本说明用于让 `stkmanager_bot` 了解当前接待网站项目的文档产出、审核、上传和服务器目录规则，便于后续接手或协同处理文档相关事务。

---

## 二、当前文档处理流程
默认流程如下：

1. **先在本地产出文档**
   - 需求文档
   - 改动清单
   - 回归矩阵
   - 发布说明
   - handoff 文档
   - Excel/Markdown 文档产物

2. **由 main 审核**
   - 文档草稿不能直接视为正式归档版本
   - 审核通过后，才进入上传阶段

3. **上传到服务器项目目录**
   - 上传后的版本默认视为“已审核版”
   - 服务器目录不应混入草稿、无审核版本或临时杂项

---

## 三、服务器目录规则
### 1. 服务器
- 当前关注服务器：`47.80.75.194`

### 2. 项目共享根目录
- `/srv/jojo-docs`

### 3. 项目隔离规则
每个项目必须使用**单独目录**，不同项目文件不得混放。

统一规则：
- `/srv/jojo-docs/<project-name>/`

推荐结构：
- `/srv/jojo-docs/<project-name>/docs/`
- `/srv/jojo-docs/<project-name>/uploads/`
- `/srv/jojo-docs/<project-name>/archive/`
- `/srv/jojo-docs/<project-name>/temp/`

---

## 四、接待网站项目当前目录
项目名：`event-reception-system`

当前目录口径：
- 项目根目录：`/srv/jojo-docs/event-reception-system/`
- 文档目录：`/srv/jojo-docs/event-reception-system/docs/`
- 上传材料目录：`/srv/jojo-docs/event-reception-system/uploads/`
- 历史归档目录：`/srv/jojo-docs/event-reception-system/archive/`
- 临时目录：`/srv/jojo-docs/event-reception-system/temp/`

---

## 五、文档职责分工
### 1. doc-writer
负责：
- 需求文档
- 改动清单
- Excel
- 回归矩阵
- 发布说明
- handoff 文档

### 2. main
负责：
- 审核文档
- 判断是否可上传
- 对外确认“已审核 / 已上传”状态

### 3. stkmanager_bot 若参与时的建议职责
可负责：
- 读取当前文档目录结构
- 理解项目文档归档规则
- 协助维护文档目录整洁
- 在不改动敏感信息的前提下，协助补充文档说明、目录说明、交接说明

默认不应直接做的事：
- 未经审核就上传正式文档
- 把不同项目文档混放到同一目录
- 在说明文档中传播 SSH 密码、敏感登录信息

---

## 六、安全边界
本说明只包含：
- 文档流程
- 项目目录规则
- 服务器路径信息
- 协作分工说明

本说明**不包含**：
- SSH 密码
- 登录凭据
- 私钥
- 其他高敏认证信息

敏感信息不应在群聊直接传播。

---

## 七、建议执行口径
如果 `stkmanager_bot` 需要配合当前项目文档线，建议默认遵循：

**文档产出 → main 审核 → 上传服务器项目目录 → 标记为已审核版**

并始终遵守：
- 每个项目单独目录
- 文档目录和上传目录分层清楚
- 草稿与正式版分清
- 不公开敏感登录信息

---

## 八、本地文件位置
本文件保存在：
- `projects/event-reception-system/event-reception-system/docs/stkmanager-bot-handoff-server-docs-20260317.md`
