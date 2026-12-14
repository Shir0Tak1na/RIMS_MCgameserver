# 开局前的大厅等待：玩家在跑酷塔上，地图在后台构建
# 60 秒倒计时（可在 /function pubb:cfg 里改）结束后入场；地图没建完就继续等
execute if score state br_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state cp_state matches 1.. run return 0
function pubb:game/stop
function pubb:lobby/tp
# 进大厅就先清空背包与状态：避免上一局的装备/药水带进等待区
# 只清参赛者（生存 / 冒险）：创造与旁观是观众，不动他们的背包
execute in pubb:arena run execute as @a[gamemode=survival] run function pubb:game/lobby_clear
execute in pubb:arena run execute as @a[gamemode=adventure] run function pubb:game/lobby_clear
# 只把生存转成冒险；创造 / 旁观原样保留（下面 start 时按观众处理）
execute in pubb:arena run gamemode adventure @a[gamemode=survival]
# 重置击杀信息状态
scoreboard players reset @a kf_dmg
scoreboard players reset @a kf_attacker
scoreboard players reset @a kf_last
scoreboard players reset @a kf_cause
scoreboard players reset @a kf_hp
tag @a remove kf_hurt
setworldspawn -361 92 -307
scoreboard players set state rims_game 1
scoreboard players set #map_ready rims_game 0
scoreboard players set #wait_extra rims_game 0
function pubb:mapgen/all
scoreboard players set state rims_game 2

# 常量 20 兜底：万一 cfg/init 没跑到，也不会把秒当 tick 用
execute unless score #20 rims_cfg matches 20.. run scoreboard players set #20 rims_cfg 20
# 秒 → tick，配置缺失时按 60 秒
execute if score cfg_lobby rims_cfg matches 1.. run scoreboard players operation lobby_time rims_game = cfg_lobby rims_cfg
execute unless score cfg_lobby rims_cfg matches 1.. run scoreboard players set lobby_time rims_game 60
scoreboard players operation lobby_time rims_game *= #20 rims_cfg

bossbar add phase_barwait {"text":"- Lobby -","color":"green","bold":true}
bossbar set phase_barwait style progress
bossbar set phase_barwait color green
bossbar set phase_barwait name {"text":"- Lobby -","color":"green","bold":true}
execute store result bossbar phase_barwait max run scoreboard players get lobby_time rims_game
execute store result bossbar phase_barwait value run scoreboard players get lobby_time rims_game
bossbar set phase_barwait players @a
bossbar set phase_barwait visible true

tellraw @a {"text":"[Game] 大厅等待开始，倒计时结束后入场。","color":"aqua"}
tellraw @a {"text":"[dbg] lobby 已启动，倒计时开始","color":"dark_gray"}
schedule function pubb:game/lobby_tick 1t