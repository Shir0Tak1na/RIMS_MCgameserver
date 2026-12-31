# RFM-008 — Multi-instance UI Isolation Spike

- 日期：2026-12-30（Asia/Shanghai）
- 分支：原实验为 `spike/rfm-008-ui-isolation`，基于本地 `fabric/rewrite` 提交 `30e43c9a`；2026-12-31 Chat 补测位于续作分支 `spike/rfm-008-chat-arbitration`（同一历史 + 两处诊断扩展）。仅隔离实验，不合并生产。
- 试验模块：`:spikes:rfm-008`，Fabric/Loom 服务端诊断模组，无生产项目依赖，不进入正式 JAR。
- **结论：`Validated（限定于本地双玩家诊断原型；带生产化条件；待 v3.2 独立复核）`。** 两个正版 Java 账号 `Sh1noMio` / `RyuTak1` 在同一 MC26.4.1 服务端并发实测：定向通道可每玩家隔离并独立清理；vanilla 高层 sidebar/team 是服务器共享状态，会互相覆盖，不能作为实例私有 UI 依赖。2026-12-31 已补测 Chat：服务器生成的定向 system chat 可每玩家隔离，原生玩家聊天与全服广播是共享全局通道；详见 §8。报告自评不等于独立复核通过或正式 Issue 关闭。

## 1. 范围

验证多实例/多玩家 UI 的实际作用域、并发串扰、清理与恢复；对不能隔离的高层 API 记录替代方案。本 Spike 仅为诊断模组与真实验证，不是生产 UI 服务；未测通道不得进入实例级核心依赖。

## 2. 诊断实现与产物

- 实验 JAR：`spikes/rfm-008/build/libs/rims-rfm008-spike-0.1.0-m0.jar`，12,338 bytes，SHA-256 `181e719112f1c21cfdd5e699c469b674a06d899bb299a4d8a343c4f1fc157f17`。生产 JAR 未变：108,854 bytes / `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`。
- `/rimsui apply` 给调用者建立定向 UI；`clear` 只清理调用者；`status` 查看租约；`reset`（op）清全部诊断状态。op 诊断 `global-sidebar` 调用 vanilla `Scoreboard.setDisplayObjective(SIDEBAR, objective)`；`global-team` 重建固定名 `rimsui_shared` 的 `PlayerTeam` 前缀。
- 隔离服 `_rfm008_spike_server_20261230` 只加载 Fabric API 与 RFM-008 JAR；online-mode=true、127.0.0.1:25579，仅白名单测试账号，临时 op 测试后恢复 `[]`，服务端正常停止 exit0。

## 3. 通道作用域与真实双客户端结果

| 通道 | 实验隔离方式 | 真实观察 | 生产建议 |
|---|---|---|---|
| Actionbar | 直接向目标发 `ClientboundSetActionBarTextPacket` | 两人只看到自己的标签；单边 clear 不影响另一边；短暂自然消退 | 可作实例私有瞬时 UI |
| Title/Subtitle | 直接发动画/标题/副标题包，clear 用 `ClientboundClearTitlesPacket` | 两人只看到自己的标题；无串扰 | 可隔离，须管理租约/清理 |
| BossBar | 每玩家独立 UUID 的 `ServerBossEvent`，仅 `addPlayer` 目标 | 两人各自看到自己的蓝色 BossBar；单边 clear 不清另一边；global-sidebar/team 后两边仍各自保持 | 可作每玩家 UI；需管理 UUID/上限/生命周期 |
| Tab header/footer | 直接向目标发 `ClientboundTabListPacket`，空组件清除 | 各见自己的页头页脚；单边 clear 不影响另一边；全局干扰不影响此通道 | 可隔离；仅指页头页脚，不是玩家列表条目 |
| Sidebar（定向替代） | owned objective/score，只向目标发 `ClientboundSetDisplayObjectivePacket(SIDEBAR,ownObjective)` | 两人各见 `RIMS-UI SH1NOMIO` / `RIMS-UI RYUTAK1`；单边 clear 不影响另一边 | 仅定向显示包可用于并发隔离；生产需命名/清理/隐私评审 |
| Sidebar（高层全局 API） | `Scoreboard.setDisplayObjective(SIDEBAR,rimsui_global)` | `RyuTak1` 执行后两客户端都变 `RIMS-UI GLOBAL RYUTAK1`；`Sh1noMio` 再执行后两边都变 `GLOBAL SH1NOMIO`；BossBar 不变 | 禁止并发实例使用全局 display slot；限单实例/拒绝冲突/降级 |
| Team 前缀 / Tab 名字 | 固定共享队 `rimsui_shared` 的 `setPlayerPrefix/addPlayerToTeam` | `Sh1noMio` 执行后其全局前缀生效；`RyuTak1` 再执行重建共享队，前者前缀消失后者生效；BossBar 不变 | 高层 Team 是全局共享；不可作实例私有前缀；可评估唯一命名+接受全局可见，或定向 player-info 包（未测），否则拒绝/降级 |

Team 前缀/Scoreboard 条目是服务器全局状态，两边看见同一结果属于其真实作用域而非串包；风险在两个独立逻辑实例共用名字时后写覆盖先写。

## 4. 清理、断线与原始证据

- **单边 clear**：用户确认 “the ui gone oneside by oneside. the clear operation does not have impact on other one.” 服务端日志分别记录带 label 的 `RIMS_UI clear`。
- **全局写入不改变个体 BossBar**：用户确认 “在bossbar不变动的情况下，谁执行global-sidebar就变成谁的sidebar。” `global-team` 后确认 “现象与预期相符”。日志记录 owner/label 先后变化。
- **全局状态不会因单玩家断开自动回滚**：`rimsui_global`/`rimsui_shared` 是服务器级状态，诊断 `reset` 才清；生产必须有所有者/引用计数/释放策略，不能靠某人退出恢复。
- **断线清理**：21:23:06 `RyuTak1` 断开，日志 `RIMS_UI disconnect_cleanup player=RyuTak1 label=RYUTAK1 bossbarCleared=true directedSidebarRemoved=true`；另一名 `Sh1noMio` 租约仍在服务端。之后控制台 reset 记录 `clear player=Sh1noMio label=SH1NOMIO ... reset_all remainingLeases=0`；全局 team 保持最后写入的 `[RIMS-UI RYUTAK1]` 归属。
- **重要线程发现**：断线回调日志线程是 `Netty NIO IO #8`，Fabric `ServerPlayConnectionEvents.DISCONNECT` 在该路径直接调用了诊断清理修改 bossbar/scoreboard。事件确实触发清理，但实验清理未切回服务器线程，不能作为生产线程安全实现；正式实现必须调度到服务器线程并补重连/停服竞态测试（关联 RFM-014）。
- 原始完整日志：[rfm008-ui-isolation-session.log](evidence/rfm008-ui-isolation-session.log)（138行，11980 bytes，SHA-256 `42c65ef86d83d2d4c3712f70b256aa8a7c68f339529e3177ad8abc2d2f050557`）。未记录密码/令牌。

## 5. 复现与验证范围

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew :spikes:rfm-008:build --no-daemon --console=plain
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

最终门禁：RFM006 OK 7 声明边；生产测试92/92；打包80/80、64自有class、错误0；生产 JAR 未变。RFM-008 尚无独立 JUnit 专项测试，证据来自真实编译/服务端及双正版客户端并发观察；不把生产92项冒算为RFM-008专项测试。

## 6. 限制与生产化条件

1. 只测列出的通道。未测 per-viewer player-info entry display name（可能作 Team 定向替代）、实体名牌 metadata、team 颜色/碰撞副作用、BossBar music/darken/fog、>2人或高频刷新；未测项不得作为实例核心依赖。
2. 定向侧栏虽显示隔离，底层 objective/scores 仍建在服务器全局 Scoreboard，可能全局广播并被其他客户端缓存；证明的是显示作用域隔离，不是数据保密或无限资源。生产需每实例/玩家唯一命名、引用释放、限额与防泄露。
3. 断线回调在 Netty IO 线程执行是实验实现的线程安全缺陷；生产必须 marshal 到服务器线程，补幂等/重连/停服竞态测试。
4. Actionbar/Title 持续、叠加与客户端关闭提示等设置未量化；持久通道 BossBar/Tab header-footer/定向 sidebar 已实测。
5. Team/Tab 名字全局共享风险已确认。生产建议：sidebar 用定向显示包或拒绝并发；actionbar/title/BossBar/Tab header-footer 定向；Team/名字前缀不得做实例私有依赖，除非设计验证定向替代或全局唯一命名+明确接受跨实例可见。
6. 生产 UI 服务需统一 owner/lease/release 抽象、玩家离开/实例结束/重连/停服清理顺序、限额与性能预算；本实验不直接合入。

## 7. 决策

RFM-008 风险已有足够可复现结论，可本地收口为限定 `Validated`：禁止把 vanilla 全局 `Scoreboard.setDisplayObjective` 与共享 `PlayerTeam` 当作多实例私有 UI；采用每玩家定向通道，对不能隔离的高层状态拒绝并发或降级。生产前须修复断线线程调度并补自动测试；其他 Phase2/3 门槛不被本报告自动关闭。

## 8. Chat 补测（2026-12-31，续作分支 `spike/rfm-008-chat-arbitration`）

- **目的：** v3.2 状态矩阵指出原 RFM-008 报告 Chat 未测，不能完整结项。本次只补 Chat 传输作用域与清理结论，不改已实测的其他 UI 类型，也不把实验模块并入生产。
- **诊断实现：** `UiIsolationService.sendDirectedChat(ServerPlayer)` 调用 `player.sendSystemMessage(Component.literal("RIMS-CHAT " + label + " | directed"), false)`，只向该玩家连接发送 server-authored system chat；`broadcastGlobalChat(server, actor)` 调用 `server.getPlayerList().broadcastSystemMessage(Component.literal("RIMS-CHAT " + label + " | global"), false)` 广播给当前全部在线玩家。命令 `/rimsui chat`（执行者本人，无 op 要求）与 `/rimsui global-chat`（op2，仅隔离诊断）均为即时消息，不写共享 Chat 状态、不建 lease、不发送玩家签名聊天。
- **产物与环境：** 新实验 JAR `rims-rfm008-spike-0.1.0-m0.jar`，**13,071 bytes，SHA-256 `07067abe9ad641ba3478b323c44a1ea05cd17e5e865ca8e7af8ac94d36eabcc8`**。同一隔离服 `_rfm008_spike_server_20261230`，MC26.4.1 / Java25，`127.0.0.1:25579`，`online-mode=true`、白名单只含 `Sh1noMio` 与 `RyuTak1`；临时授予两账号 op，测试后 deop 并恢复 `ops.json=[]`。
- **真实双客户端观察（用户明确回报“预期完全相符”）：** 两正版客户端同时在线（日志 20:38:27 Sh1noMio 登录，20:39:37 RyuTak1 登录，无第三方）。
  1. Sh1noMio 在 20:40:59 执行 `/rimsui chat`，服务端日志 `RIMS_UI chat_directed player=Sh1noMio label=SH1NOMIO delivery=own_connection_only scope=per_viewer`；RyuTak1 在 20:41:19 执行同一命令，日志 `player=RyuTak1 label=RYUTAK1`。两名用户确认：**各自只收到自己的定向行 `RIMS-CHAT SH1NOMIO | directed` / `RIMS-CHAT RYUTAK1 | directed`，没有看到对方的定向行。** 因而服务器生成的定向 system chat 可按玩家连接隔离，不依赖全局 Chat 广播。
  2. Sh1noMio 执行 `/rimsui global-chat`，20:43:10 服务端日志 `System chat: RIMS-CHAT SH1NOMIO | global` 及 `RIMS_UI chat_global owner=Sh1noMio label=SH1NOMIO recipients=[Sh1noMio, RyuTak1] scope=server_global`。用户确认：**两个客户端都收到同一条 global 消息。** 该高层广播是服务器全局共享通道，不是 per-instance。
  3. 原生客户端聊天：20:43:35 服务端记录 `<Sh1noMio> chat from shinomio`；20:43:46 记录 `<RyuTak1> chat from ryutaki`。用户确认：**普通玩家聊天在两边都可见。** 这与 server-global 广播一致；定向 system chat 的结果不能外推为原生玩家聊天可私有隔离。
- **结论与替代策略：** Chat 同时存在两种传输语义：服务器生成的 system chat 可定向至单个连接（适合实例私有的系统提示/结算消息）；原生玩家聊天与显式全服广播是共享的服务器全局通道，不能承诺 per-instance 私有。后续生产（RFM-030/ADR-REV-006）应：实例系统消息使用每玩家定向 `sendSystemMessage`/system-chat packet；全服玩家 Chat 作为单一全局资源，采用明确实例前缀/频道标识、所有权或全局仲裁；若产品要求实例私有玩家聊天，必须另有取消原生广播并安全重分发的规格与签名/审计/重连验证，不能直接声明 Team 或 Chat 已隔离。不得把定向 system chat 的成功当作原生广播隔离证据。
- **证据与收尾：** 原始服务端日志 [rfm008-chat-20261231.log](evidence/rfm008-chat-20261231.log)，108行，7,824 bytes，SHA-256 `e75665959538d2378147aa3fbab53d60075f530e8c271d0b31905214c7215c5e`（其中 20:41–20:42 的 `global_sidebar_clear/global_team_clear existed=false` 是操作者误触 clear-global 的空操作，不影响 Chat 消息观察）。20:44:21 临时 op 全部撤销，`reset_all ... remainingLeases=0`，正常 `stop` 退出码0，端口无监听，ops `[]`。客户端接收内容为用户实机观察，服务端日志只证明发送路径/recipients，不冒充抓包；未测 >2 人、重连、聊天签名/举报/过滤、聊天组件样式、全局 Chat 仲裁实现或性能。
- **状态：** Chat 缺测已补齐；RFM-008 报告自评可更新为限定范围 `Validated`（Sidebar、BossBar、Actionbar、Team 前缀、Tab header/footer、定向 Sidebar、Chat 的作用域与限制均有真实证据；高层全局 UI/Chat 采用拒绝并发、定向替代或全局仲裁，不宣称 per-instance）。独立复核仍 Pending，正式 Issue 仍未关闭，生产代码未改，Phase 3 继续 CLOSED。
