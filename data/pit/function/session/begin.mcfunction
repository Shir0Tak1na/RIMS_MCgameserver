# 由 pit:join（空闲时直接进入）或 pit:resume 在 #state pit_state=0 时调用：
# 解析并校验活动地图 → 占区块并覆盖无刷怪群系 → 清空管理区 → 调用地图 build 钩子 → 恢复原版最大边界并激活会话。
function pit:map/resolve
# 场地 x/z=-57..57 落在区块 -4..3 内：forceload 参数是方块坐标，-64..63 才覆盖这 8×8=64 个区块。
# （旧写法 forceload add -4 -4 4 4 只占区块 -1..0 的 2×2=4 块，导致 wipe/build 跨未加载区块失败。）
execute in pit:arena run forceload add -64 -64 63 63
# 天坑维度使用无自然刷怪的自定义生物群系 pit:arena；新生成区块直接继承，已生成区块用 fillbiome 覆盖本场区域。
execute in pit:arena run fillbiome -64 -64 -64 63 319 63 pit:arena
# 管理区 x/z=-57..57、y=-16..80（115×115×97）统一清空为空气；建图失败时也借此清掉上一张图的残留。
execute in pit:arena run function pit:map/wipe
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
# 核心只调用当前活动地图的 build；不再对玩家施加围墙或高度边界。
scoreboard players set #build_ok pit_tmp 0
execute in pit:arena run function #pit:map/build
execute unless score #build_ok pit_tmp matches 1 run function pit:map/build_failed
execute unless score #build_ok pit_tmp matches 1 run return 0
# 天坑不设对局边界：清除上一场可能遗留的收窄世界边界，恢复原版最大范围。
execute in pit:arena run worldborder set 59999968
# 每场击杀榜从零开始；玩家入场时用个人累计击杀建立初始显示分。
scoreboard players reset * pit_rank
# 新会话编号：用于识别上一场遗留在离线和在线玩家身上的 pit_player 身份
scoreboard players add #sid pit_tmp 1
scoreboard players set #state pit_state 1
scoreboard players set #uptime pit_tmp 0
scoreboard players set #hud_t pit_tmp 0
function pit:session/activate
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"对局已开启。点击 ","color":"yellow"},{"text":"[加入战斗]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:join"},"hover_event":{"action":"show_text","value":"/function pit:join — 进入天坑"}},{"text":" 进入独立维度。","color":"yellow"}]
