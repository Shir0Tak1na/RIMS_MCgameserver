# RIMS 已知限制

当前实现的真实边界，每条一行；出现新限制时在这里追加，不要把未实现的当已实现。

- 地图重置只覆盖平台层：`/pubbgame stop` 只把 spawn 平台那一层重写为平滑石，平台上方玩家放置的方块会保留。
- `build` 状态不持久化：mapgen 结果只在内存（`mapgen=idle|built|degraded`），服务器重启后回到 `idle`，需要重新 `/pubbgame build`。
- arena 单维度复用：只有一个 `rims:arena` 维度，同一时间只能跑一局，没有维度池或租约。
- 对局名单不落盘：`MatchFlow` 与名单仍在内存，重启后回到 `IDLE` 且名单为空；只有进场快照会落盘，玩家重连时按 UUID 交还。重启前正在进行的对局不会续局。
- 快照是单文件：写在 `<world>/rims/arena-snapshots.nbt`（格式版本 1、UUID 为键，捕获／每步进度／删除都立即写盘，临时文件 + 替换）；文件不可读或版本不认识时改名为 `.corrupt` 并记 WARN，不猜测内容。恢复进度（位置 / 清空对局背包 / 物品 / 游戏模式）同样落盘，中断后可续做。
- 死亡界面不立即恢复：玩家在死亡界面（或已 `isRemoved`）时恢复被推迟（`DEFERRED`），快照保留，由 `AFTER_RESPAWN` 与重连重试。26.4.1 实机已验证该时序；其他版本与「重生期间再次死亡」仍未验证。
- 断线即淘汰已实现，续赛没有：对局中断线按淘汰处理并广播（D-03），重连不会复活；需要「重连接续赛」应另立功能。
- 开局就绪检查是同步的：`/pubbgame go` 只有在所有存活参赛者都成功送入 arena 时才进入 `RUNNING`，否则把已送入的人送回原状态并拒绝开局；传送仍是同步调用，大服务器上的耗时未测。
- 地图脏状态需人工 `rebuild`：PLACE 阶段失败记为 `rebuild_required`，普通 `build` 不再重试这些槽位；若操作者忽略提示，地图会一直是 `rebuild_required`。
- 场内物品不随玩家带出（D-01 已确认为完全隔离）：离场顺序是 位置 → 清空对局背包 → 交还原背包 → 游戏模式，清空范围与快照一致（36 存储 + 4 护甲 + 1 副手，共 41 槽），场内战利品就此丢弃。只有快照背包在该原位放不下时（例如玩家在原点期间又捡了东西），堆叠才会落在原点并告警。
- `BODY`/`SADDLE`（41/42 槽）不隔离：隔离、清空与快照都只覆盖 36 存储 + 4 护甲 + 1 副手，共 41 槽；这两个槽位既不会清空，也不会恢复。
- 末影箱、经验、合成格与光标物品不隔离：这些不在快照范围内，离场也不会被清空或恢复。
- 离线淘汰已实机覆盖：断线淘汰走的就是 `ELIMINATED_OFFLINE` 分支（名单变更 + 广播，无 spectator 切换），26.4.1 已用 `/kick` 验过。
- mapgen 的 `rebuild_required` 只单测：没有在真机上注入过 PLACE 阶段失败，脏状态与「普通 build 拒绝重试」只有单元测试与格式测试覆盖。
- 颜色需客户端确认：聊天/提示颜色在服务端按 tone 设定，实际渲染需要客户端确认。
- 快照解码失败即拒绝（R-002）：非空槽位解码失败会整条记录拒绝，原始 NBT 另存为 `arena-snapshots.rejected-<millis>.nbt`（含 `reasons`）；该记录不会被恢复，玩家保持当前背包，需人工从隔离文件恢复。整档不可读时改名为 `.corrupt-<millis>.nbt`，不覆盖旧副本。
- 弹射物归属不落盘（R-001）：记录只在内存，服务器重启后为空（弹射物本身也不跨重启）；只对「刚生成且 owner 是玩家」的弹射物记录，加载自磁盘的弹射物不记录；弹射物武器目前只认麒麟弓，其余五件仅近战触发。
- 战利品未支持修饰：`set_attributes` 16 项、`toggle_tooltips` 1 项在 v2 没有对应表达，转换器显式记入 `unmapped`，不会静默丢弃。
- 生产战利品池未入库：40 个池需要按 [LOOT_AUTHORING_V2](docs/architecture/LOOT_AUTHORING_V2.md) §8.1 从 `main` 的冻结数据生成并导入 `config/rims/loot`；仓库里只有 3 个 starter 示例池。
- 概率验收未做：目前只核对「池/条目/修饰/tag 缺失」计数，尚未做档位与类别的分布 TVD 对照（计划案 §3.3）。
- PUBB 运行时只有弹射物记录：`PubbRuntime` 当前只持有 `PubbProjectileWeapons`；Session、毒圈、轰炸、陷阱、火箭筒、统计的运行时对象尚未建立（见 docs/architecture/PUBB_IMPLEMENTATION_AUDIT.md）。
- 14 条 tick 链只计数：除 `pubb:game/flow` 与 `pubb:hud/tick` 外，其余链体的旧版逻辑尚未迁移。
- 模组内携带 31 个冻结地图结构：`data/pubb/structure/*.nbt` 共 8.6 MB（打包后 jar 2.39 MiB）；改动这些 nbt 会同时改变地图内容与 jar 体积，且它们现在被 packaging 门禁逐条登记。
- `/pubbgame map` 会清空 arena 的 65..319（含 y=99 的 spawn 平台），建图后平地出生会踩空；命令不带 seed 参数（Fabric 拒绝非原版参数类型），seed 只在聊天与日志回显。
- 建图不常驻 forceload：240×240 的 256 个区块按需加载，因此建图后无玩家区域会卸载（旧版全程 forceload）。