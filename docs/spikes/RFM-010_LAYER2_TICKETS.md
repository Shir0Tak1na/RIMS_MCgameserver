# RFM-010 — Layer 2: Real Fabric ChunkTicket Lifecycle (addendum)

日期 2026-12-30；分支 spike/rfm-010-arena-ownership，基于生产 fabric/rewrite@30e43c9a。本地实验，不合并、不 push。

**状态更新：整体 RFM-010 仍为 Inconclusive。** Layer 1 纯 Java 空间归属 12/12 测试通过；本补充验证了真实 Fabric ChunkTicket 的申请、两/三 Arena 同时加载、单边释放、幂等二次释放与优雅重启不留私人 ticket。实体、弹射物、爆炸、方块重置、持久/崩溃票与性能仍未测，RFM-011 不解锁。

## 构建与设计

- 最终实验 JAR：spikes/rfm-010/build/libs/rims-rfm010-spike-0.1.0-m0.jar，23,205 bytes，SHA-256 11ef4158a3d60f4f4b7db5e4e848c63131258910da8dba7e2c350b0fa38f9a1d。模块已改为 Loom Fabric 服务端诊断模组，仍不进生产 JAR。
- 隔离克隆 _rfm010_spike_server_20261230 只装 Fabric API + RFM-010 JAR；命令 /rimsarena acquire|release a|b|c、status、reset 由控制台在服务器线程调用。
- 私人 TicketType timeout=0 flags=LOADING|SIMULATION(6) persist=false；acquire 在 Overworld ServerChunkCache 用 addTicketWithRadius(type, ChunkPos(center), 2)，release 用相同 type/center/radius removeTicketWithRadius 并释放纯 Java claim。
- 固定 80x80 block Arena：A rims-spike:arena_a owner instance-alpha center chunk(100,100) footprint chunks98..102；B arena_b owner instance-beta 最终 center(130,130) footprint128..132；C arena_negative owner instance-gamma center(-10,-10) footprint -12..-8。每个 footprint25区块列。status 用 getChunkNow 逐列计数并记录 getChunkDebugData(center)。

## 实测（最终坐标/最终构建）

- 初始 leases=0 indexSize=0，A/B/C footprintLoaded 全0/25，centerDebug=[null]。ServerChunkCache.hasActiveTickets() 在私人 ticket 成功加载时仍可能 false，不能当租约计数。
- acquire A/B/C 后 A25/25、B25/25、C25/25；loadedChunks 恰好各为中心5x5区块列，C 实际覆盖负坐标 -12..-8，centerOwner 分别 alpha/beta/gamma，centerDebug 全为 level31、St full、Ch full、ENTITY_TICKING。无玩家在线时私人 ticket 也可加载远区。
- release A 第一次：indexSize2 leases2；等待后 A0/25 centerOwner unowned centerDebug null，B/C各25/25所有者不变。第二次 release A 返回 ALREADY_RELEASED，不影响其他票。
- 再 release B：等待后 A0/25、B0/25、C仍25/25。证明同维度多个不相邻 Arena 的加载/释放互不连带。此时保留 C active 并优雅 stop exit0。
- 同目录重启：mod 新进程 leases0 index0，A/B/C全0/25；随后玩家正常登录，远期区域无残留加载。world/data 无相关 ticket 存档（私人类型 persist=false）。优雅停启无私人票/区块泄漏；硬杀、断电和 persistent ticket 未测。
- 原始日志：[重启前最终运行](evidence/rfm010-ticket-before-restart.log)128行11804B SHA ac7fb58f1ed506218d03b520315b90c4df5371a015bed3a7acf77ce37b906c4b；[重启后空租约检查](evidence/rfm010-ticket-after-restart.log)93行6717B SHA fd85471812c26da5f18b6ffdde8f6ab02ec60552f862ee8857760e05e1d2a4d4。两次exit0，端口无监听。

## 调试发现

- 早期 B 放 chunk(120,100) 时，A 与 C 的私人 ticket 都成功加载25/25，但 B 即使单独 release/reacquire、等待超过30秒仍0/25，centerDebug 已显示 level31/full，日志无异常。将 B 改为(130,130)后三者全部加载。根因未确认，可能是该世界特定位置生成停顿或其他未定位因素；不能宣称对所有坐标稳定，生产须有加载超时监控与隔离/重试。
- 私人 TicketType 未注册注册表；persist=false 因而本次优雅重启不保留。生产必须正式注册/持久策略并验证 codec、崩溃恢复与保留期。

## 尚未验证 / 结论

第一层纯 Java 加第二层部分真实生命周期已验证；尚未验证实际 RIMS 实体、掉落物、弹射物、爆炸、生物越界传播，方块重置/地图回滚（RFM-011），持久/硬杀票，卸载延迟上限，长期实体 tick，高并发 Arena、玩家卸载重连竞态。实验命令、内存锁/索引均非生产实现。整体保持 Inconclusive，不提升正式契约，不合入生产，不解锁 RFM-011。
