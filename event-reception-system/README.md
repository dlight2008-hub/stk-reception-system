# 活动人员接待系统（MVP 骨架）

这是一个基于 **Java 17 + Spring Boot + Maven + Thymeleaf + Spring Data JPA + MySQL** 的活动人员接待系统 MVP 骨架。

当前阶段已完成：
- 项目骨架初始化
- 首页看板基础页面
- 核心领域模型初版
- 数据库核心表设计文档
- MVP 模块拆解与页面规划

## 1. 技术栈

- Java 17
- Spring Boot 3.3.x
- Spring MVC
- Thymeleaf
- Spring Data JPA
- MySQL 8+
- Maven

## 2. 运行前准备

建议先创建数据库：

```sql
CREATE DATABASE event_reception DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

然后通过环境变量配置数据库连接，不要把生产密码写进代码。

### Windows PowerShell

```powershell
$env:DB_URL="jdbc:mysql://127.0.0.1:3306/event_reception?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME="your_user"
$env:DB_PASSWORD="your_password"
$env:JPA_DDL_AUTO="update"
```

### Linux / macOS

```bash
export DB_URL="jdbc:mysql://127.0.0.1:3306/event_reception?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
export DB_USERNAME="your_user"
export DB_PASSWORD="your_password"
export JPA_DDL_AUTO="update"
```

## 3. 启动方式

在项目目录下执行：

```bash
mvn spring-boot:run
```

或者先打包：

```bash
mvn clean package
java -jar target/event-reception-system-0.0.1-SNAPSHOT.jar
```

启动后访问：

- 首页看板：<http://localhost:8080/>
- 活动管理：<http://localhost:8080/events>
- 人员管理：<http://localhost:8080/participants>
- 住宿分配：<http://localhost:8080/allocations>
- 物资统计：<http://localhost:8080/materials>

## 4. 当前目录结构

```text
event-reception-system/
├─ pom.xml
├─ README.md
├─ docs/
│  ├─ mvp-plan.md
│  └─ schema.sql
└─ src/
   ├─ main/
   │  ├─ java/com/example/eventreception/
   │  │  ├─ controller/
   │  │  ├─ domain/
   │  │  │  ├─ entity/
   │  │  │  └─ enums/
   │  │  ├─ repository/
   │  │  ├─ service/
   │  │  └─ EventReceptionSystemApplication.java
   │  └─ resources/
   │     ├─ static/css/
   │     ├─ templates/
   │     └─ application.properties
   └─ test/
```

## 5. 当前已做的合理默认假设

1. 人员类别先抽象为两类：`CATEGORY_A`、`CATEGORY_B`，后续页面可映射为业务名称。
2. 房间在单次活动内归属唯一类别，且只能住单一性别。
3. 入住天数先按 `参会结束日期 - 参会开始日期` 计算晚数；若同日来回则为 0 晚，可在下一阶段按业务改成至少 1 晚。
4. 物资分两类来源：
   - 按人员类别定义的人均物资
   - 按房间定义的每房物资
5. 统计采用“实时汇总优先”，快照表作为后续留档/导出基础。

## 6. 下一阶段开发建议

1. 完成活动管理 CRUD（活动、房间、床位初始化）
2. 完成人员录入与入住天数自动计算
3. 完成住宿分配校验与手动分配页面
4. 完成物资统计汇总逻辑
5. 完善首页看板数据
6. 增加初始化样例数据与基础校验
