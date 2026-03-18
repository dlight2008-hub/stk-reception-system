# 47.80.75.194 服务器说明（本地稿，2026-03-17）

## 1. 服务器定位
- 服务器地址：`47.80.75.194`
- 当前用途口径：作为项目文件管理服务器使用
- 当前已确认的共享项目根目录：`/srv/jojo-docs`

## 2. 项目目录规则
后续项目文件默认统一放在：
- `/srv/jojo-docs/<project-name>/`

每个项目必须独立目录，不同项目文件不得混放。

推荐标准结构：
- `/srv/jojo-docs/<project-name>/docs/`
- `/srv/jojo-docs/<project-name>/uploads/`
- `/srv/jojo-docs/<project-name>/archive/`
- `/srv/jojo-docs/<project-name>/temp/`

## 3. 已确认的文件管理口径
- 文件管理用户：`jojoDoc`
- 该用户用于管理 `/srv/jojo-docs` 这棵项目文件树
- 后续新项目默认在该目录下创建独立子目录

## 4. 当前接待网站项目对应目录
接待网站项目建议/当前使用结构：
- `/srv/jojo-docs/event-reception-system/`
- `/srv/jojo-docs/event-reception-system/docs/`
- `/srv/jojo-docs/event-reception-system/uploads/`
- `/srv/jojo-docs/event-reception-system/archive/`
- `/srv/jojo-docs/event-reception-system/temp/`

## 5. 文档上传流程（当前规则）
1. 文档先在本地项目目录产出
2. 由 `main` 审核
3. 审核通过后上传到服务器项目目录
4. 服务器上的文档默认视为“已审核版”

当前接待网站文档目录口径：
- `/srv/jojo-docs/event-reception-system/docs/`

## 6. 安全说明
- 本文档只记录非敏感的服务器结构、项目目录规则和文档上传口径
- 不包含 SSH 密码、登录凭据、密钥等高敏信息
- 敏感登录信息不应放在群聊传播

## 7. 本地文件位置
本文件保存在：
- `projects/event-reception-system/event-reception-system/docs/server-47.80.75.194-summary-20260317.md`
