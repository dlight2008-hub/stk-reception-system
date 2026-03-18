# Beta QA / Release 线准备清单（基于当前 Alpha 云端部署）

## 范围与结论
- 工作分支：`beta/20260313-post-alpha`
- 本次未修改 Java 业务代码，仅补一份运维/验收说明。
- 当前 Alpha 云端“**可访问，但不可维护**”：
  - `http://127.0.0.1:8081/` 返回 `HTTP/1.1 200`
  - 但 `event-reception-system-alpha.service` 处于 `activating (auto-restart)`，原因是 **8081 端口已被手工 `nohup java -jar` 进程占用**，systemd 持续拉起失败。

## Alpha 部署位置
- 服务器：`119.29.246.36`
- 部署目录：`/opt/openclaw-handoff/event-reception-system-alpha`
- JAR：`/opt/openclaw-handoff/event-reception-system-alpha/event-reception-system.jar`
- 环境文件：`/opt/openclaw-handoff/event-reception-system-alpha/.env`
- systemd：`/etc/systemd/system/event-reception-system-alpha.service`

## 服务启停 / 状态命令
> 建议 Beta 接管时只保留 **systemd 单一入口**，不要再混用 `nohup`。

```bash
# 状态
systemctl status --no-pager event-reception-system-alpha.service

# 启动
systemctl start event-reception-system-alpha.service

# 停止
systemctl stop event-reception-system-alpha.service

# 重启
systemctl restart event-reception-system-alpha.service

# 开机自启
systemctl enable event-reception-system-alpha.service
```

### 当前线上实际风险命令（排障时需要知道）
```bash
# 找占用 8081 的进程
ss -ltnp | grep 8081
ps -ef | grep event-reception-system | grep -v grep

# 当前已观察到：存在手工启动的 nohup java 进程，占住 8081，导致 systemd 重启失败
```

## 日志查看命令
```bash
# systemd 日志（首选）
journalctl -u event-reception-system-alpha.service -n 100 --no-pager
journalctl -u event-reception-system-alpha.service -f

# 目录日志（当前手工 nohup 方式产生）
tail -n 100 /opt/openclaw-handoff/event-reception-system-alpha/app.out
tail -n 100 /opt/openclaw-handoff/event-reception-system-alpha/app.err

a# 环境文件检查
sed -n '1,120p' /opt/openclaw-handoff/event-reception-system-alpha/.env
```

## 需要手工验的关键页面
按页面主链路建议至少验一遍：

1. `/` 或 `/dashboard`
   - 看板数字是否正常显示
   - “进行中的活动”“物资统计联动”区块是否正常
2. `/events`
   - 新建活动
   - 编辑活动
   - 删除无关联活动（或确认删除失败提示是否合理）
3. `/participants`
   - 新建人员
   - 编辑人员
   - 删除人员
   - 关注入住日期/参会日期校验
4. `/rooms`
   - 新建房间并初始化床位
   - 修改房间容量
   - 重建床位
   - 删除无分配记录的房间
5. `/allocations`
   - 手工分配床位
   - 一键自动分配
   - 取消分配
   - 重点看“待分配人员 / 房间床位视图 / 当前分配记录”是否一致
6. `/materials`
   - 新增物资定义
   - 编辑/删除物资定义
   - 校对人员/房间/汇总统计是否联动变化

## 已知风险点
1. **服务管理口径不一致（最高优先级）**
   - 现状：systemd 服务存在，但实际存活的是手工 `nohup java -jar` 进程。
   - 结果：网页表面可用，但 `systemctl status` 看起来是坏的，自动重启会一直失败。
   - 直接证据：`journalctl -u event-reception-system-alpha.service` 报 `Port 8081 was already in use`。

2. **日志分散，排障入口不统一**
   - 一部分日志在 `journalctl`，一部分在 `app.out/app.err`。
   - 值班同学如果只看 `systemctl status`，会误判服务整体不可用；如果只看网页，又会误判服务健康。

3. **无反向代理 / 健康检查口径**
   - 当前仅确认本机 `8081` 可访问，未见 Nginx、域名、健康检查、进程守护统一方案。
   - Beta 若继续对外展示，建议补统一入口与健康检查。

4. **数据库直连 + `ddl-auto=update`**
   - `.env` 当前为本机 MySQL，`JPA_DDL_AUTO=update`。
   - 对 Alpha/Beta 演示方便，但对正式发布不够稳，后续应收敛到受控 schema 变更。

5. **初始化样例数据策略需确认**
   - 启动时若活动表为空会灌入样例数据；空库环境下要确认这是否符合 Beta 演示预期。

## Beta 接管前建议动作（不在本次执行）
1. 停掉手工 `nohup` 进程，恢复 systemd 为唯一启动入口。
2. 验证 `systemctl restart` 后页面仍可访问，再进入 Beta 验收。
3. 若继续云端展示，至少补一个固定访问入口和健康检查方式。
4. 保留本清单作为 Beta 值守/验收最小口径。
