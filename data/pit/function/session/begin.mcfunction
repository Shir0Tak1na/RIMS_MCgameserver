# 由 pit:plan/build 在 #state pit_state=0 时调用：占区块、清实体、重建地形并启动自续 tick。
# 场地 ±57 格落在区块 -4..4 内，只占这 81 个区块。
execute in pit:arena run forceload add -4 -4 4 4
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
execute in pit:arena run function pit:arena/build
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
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
