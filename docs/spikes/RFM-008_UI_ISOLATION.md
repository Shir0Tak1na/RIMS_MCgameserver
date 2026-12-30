# RFM-008 — Multi-instance UI Isolation Spike

- 日期：2026-12-30（Asia/Shanghai）
- 分支：`spike/rfm-008-ui-isolation`，基于本地 `fabric/rewrite` 提交 `30e43c9a`；仅本地，不 push、不合并。
- 试验模块：`:spikes:rfm-008`，Fabric/Loom 服务端诊断模组，无生产项目依赖，不进入正式 JAR。
- **结论：`Validated（限定于本地双玩家诊断原型；带生产化条件）`。** 两个正版 Java 账号 `Sh1noMio` / `RyuTak1` 在同一 MC26.4.1 服务端并发实测：定向通道可每玩家隔离并独立清理；vanilla 高层 sidebar/team 是服务器共享状态，会互相覆盖，不能作为实例私有 UI 依赖。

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
