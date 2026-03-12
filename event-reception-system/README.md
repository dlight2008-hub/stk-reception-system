# 活动人员接待系统

基于 **Java 17 + Spring Boot + Thymeleaf + Spring Data JPA + MySQL** 的活动人员接待系统。

## 当前已完成

- 项目级 `.gitignore`
- 活动管理 CRUD
- 人员管理 CRUD（自动计算入住天数）
- 房间 / 床位初始化与基础管理
- 启动时自动注入样例数据（仅在空库首次启动时执行）
- 首页看板接入真实统计数据

## 运行方式

```bash
mvn spring-boot:run
```

默认访问地址：<http://localhost:8081>（端口由 `.env` 中的 `SERVER_PORT` 控制）

## 页面入口

- 首页看板：`/`
- 活动管理：`/events`
- 人员管理：`/participants`
- 房间管理：`/rooms`
- 住宿分配：`/allocations`
- 物资统计：`/materials`

## 已提供样例数据

首次启动且数据库为空时，自动生成：

- 2 个活动
- 3 个参与人员
- 3 个房间
- 对应床位初始化数据
- 2 条床位分配记录

## 主要接口（表单提交）

- `POST /events`
- `POST /events/{id}/update`
- `POST /events/{id}/delete`
- `POST /participants`
- `POST /participants/{id}/update`
- `POST /participants/{id}/delete`
- `POST /rooms`
- `POST /rooms/{id}/update`
- `POST /rooms/{id}/reinit-beds`
- `POST /rooms/{id}/delete`
