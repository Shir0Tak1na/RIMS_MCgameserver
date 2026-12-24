# ISSUE-001：PUBB / 战桥 / 色盲派对没有显式报名，自动把全服在线玩家当成参赛者

**优先级：P0（不可逆物品损失）/ 类型：产品流程 + 架构**
**状态：待决策，本轮只修了命令层可直接限域的项，本条未关闭。**

## 现象与根因

RIMS 的四玩法里只有天弃之子有显式 `/function swon:join`（`swon_participant`）。PUBB、战桥、色盲派对的开局受理按 `gamemode=survival/adventure` 或 `gamemode=!spectator` 选「全维度在线玩家」，把所有人当参赛者：

- **PUBB（原审计 P0#1，最严重）**：
  - `data/pubb/function/plan/admit.mcfunction:14` 调 `pubb:lobby/tp`；`data/pubb/function/lobby/tp.mcfunction:3` 的 `tp @a[gamemode=!creative,gamemode=!spectator] -361 92 -307` 是跨维度选择器，把所有维度里正常生存/冒险的玩家拉到主世界等待区。
  - `admit.mcfunction:27-28` 的两条 `execute … in pubb:arena run execute as @a[gamemode=survival/adventure] run function pubb:game/lobby_clear` 实际上选中全服所有生存/冒险玩家；`lobby_clear` 执行 `clear @s`、清鞘翅、`data modify entity @s EnderItems set value []`、清效果。**末影箱内容不可逆丢失。**
  - `admit.mcfunction:32` 的 `execute in pubb:arena run gamemode adventure @a[gamemode=survival]` 把全服生存玩家改冒险。
  - `data/pubb/zone/start/begin.mcfunction:4-5` 再把全服已淘汰/冒险玩家改生存；`:8-9` `tag @a remove alive` 后给所有 `@a[gamemode=survival]` 加 `alive`（不受 `execute in overworld/arena` 限域）。后续 `:13-56` 对这个全服 alive 名单清主背包/装备/副手/末影箱/鞘翅、清经验/效果、改属性；`drop/launch` 又把 alive 拉进 arena 发装备。清包只是从大厅推迟到起跳也仍会丢。
  - `pubb:game/flow.mcfunction:52-53` 在大厅阶段仍把所有生存玩家转冒险；`game/stop.mcfunction:62-78`、`game/settle.mcfunction` 的全局属性/生命/模式/`spawnpoint @a`/清鞘翅、烟花等也覆盖未报名者。
  - 目前没有 `pubb_joined` 一类报名 tag，也没有 `/function pubb:join`。审计建议的「大厅清理加 `distance=0..`」不能单独应用：admit 时真正要参赛的人按设计还在主世界等待区，`execute in pubb:arena` + `distance=0..` 会一个都选不到；直接删掉大厅清理也无效，因为 `begin` 仍会按全服 alive 再清一次。
- **战桥**：`data/bridge/function/start_impl.mcfunction:5-6` 人数门槛和 `data/bridge/function/game/split.mcfunction:27-28` 发 `br_need` 都遍历全服 `@a[gamemode=…]`；`bridge:plan/lobby` 随后把有队标的全部拉回等待区清包、`game/go` 再拉进桥。`bridge:join/red|blue|auto` 的显式队标是好的成员资格基础，但自动开局仍会绕过它先征召所有在线生存/冒险者。
- **色盲派对**：`data/colorparty/function/start_impl.mcfunction:5-6` 与 `game/prepare.mcfunction:10-11` 对全服 `@a[gamemode=adventure/survival]` 调 `player/join`，后者无条件切冒险、清背包/效果并加 `cp_joined`；随后全体拉去等待区。服务器里正常玩主世界的人开一局派对也会被清包。
- **天弃之子**已有显式报名，不属于本条主因；其入场失败留场外者被清理的局部问题已在本轮用 `distance=0..` 修复。

## 为什么本轮没有直接改

这需要产品决定「谁算参赛者」并新增/统一报名入口，不能由修复者猜测。至少涉及：

1. 报名 UX：新命令或 `/trigger`、是否允许右键/点击加入、房主/管理员如何代为报名、开局前是否允许取消、断线重连是否保留。现有 SWON 的 `/function swon:join` 可作模板，或做成统一 `rims:join`。
2. 名单边界：报名期间人可以离开等待区；主世界路人、其他维度玩家、创造/旁观管理员都不应仅因 gamemode 被卷入。
3. 把 PUBB/Bridge/Colorparty 的登记、清包、传送、模式转换、发装、淘汰、结算恢复全部从「全服 gamemode/@a」改为按显式名单 tag（如 `pubb_enrolled`、沿用 `cp_joined` 但只从报名者生成、战桥仅消费显式 `br_red/br_blue/br_need`）。
4. 更新大量回归用例：单人测试、强制重开、计划互斥、倒计时中取消、断线重连、非参赛者物品原样。

## 建议验收

- 主世界测试小号（背包+末影箱放命名物、穿鞘翅、处于冒险模式、丢命名掉落物）未报名时，依次开 PUBB 大厅、PUBB 直开、战桥、色盲派对：小号位置/模式/背包/末影箱/属性/队伍/掉落物全部不变。
- 已报名且在大厅的玩家仍正常清包入场、得到 kit，结算回等待区无残留状态。
- 取消/异常中断只恢复本局报名名单，不触碰他人。
