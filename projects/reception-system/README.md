# Reception System

第1阶段目标：项目能启动、能连 MySQL、能打开首页 Dashboard。

## 本地运行

### 1. 配置环境变量（推荐）

PowerShell:

```powershell
$env:RECEPTION_DB_HOST="47.80.75.194"
$env:RECEPTION_DB_PORT="3307"
$env:RECEPTION_DB_NAME="reception_system"
$env:RECEPTION_DB_USERNAME="root"
$env:RECEPTION_DB_PASSWORD="你的数据库密码"
$env:SERVER_PORT="8080"
```

### 2. 启动

```powershell
.\mvnw.cmd spring-boot:run
```

## 说明

- 数据库密码未硬编码在项目配置中。
- 默认开启 `spring.jpa.hibernate.ddl-auto=update`，首次启动会自动建表/更新表结构。
- 首页地址：`http://localhost:8080/`
