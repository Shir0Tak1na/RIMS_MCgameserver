# 由 pit:join（空闲时直接进入）或 pit:resume 在 #state pit_state=0 时调用：
# 解析并校验活动地图 → 占区块 → 清空管理区 → 调用地图 build 钩子 → 建立会话并激活 tick。
function pit:map/resolve
# 场地 x/z=-57..57 落在区块 -4..3 内：forceload 参数是方块坐标，-64..63 才覆盖这 8×8=64 个区块。
# （旧写法 forceload add -4 -4 4 4 只占区块 -1..0 的 2×2=4 块，导致 wipe/build 跨未加载区块失败。）
execute in pit:arena run forceload add -64 -64 63 63
# 管理区 x/z=-57..57、y=-16..80（115×115×97）统一清空为空气；建图失败时也借此清掉上一张图的残留。
execute in pit:arena run function pit:map/wipe
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
# 活动玩家允许范围 x/z=-56..56、y=#min_y..#max_y 由各图 meta 决定；核心只调用当前活动地图的 build。
scoreboard players set #build_ok pit_tmp 0
execute in pit:arena run function #pit:map/build
execute unless score #build_ok pit_tmp matches 1 run function pit:map/build_failed
execute unless score #build_ok pit_tmp matches 1 run return 0
# 场地边界在 ±57，世界边界直径 114 将玩家挡在围墙内侧；越界兜底见 session/tick。
execute in pit:arena run worldborder center 0 0
execute in pit:arena run worldborder set 114
# 每场击杀榜从零开始；玩家入场时用个人累计击杀建立初始显示分。
scoreboard players reset * pit_rank
scoreboard players set #state pit_state 1
scoreboard players set #uptime pit_tmp 0
scoreboard players set #hud_t pit_tmp 0
function pit:session/activate
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"对局已开启。点击 ","color":"yellow"},{"text":"[加入战斗]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:join"},"hover_event":{"action":"show_text","value":"/function pit:join — 进入天坑"}},{"text":" 进入独立维度。","color":"yellow"}]
