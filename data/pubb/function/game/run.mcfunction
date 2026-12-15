# ============================================================
# 一条指令跑完整局：
#   清场 → 重建地图 → 空投进场 → 四个缩圈阶段 → 终局 → 归位
# 用法： /function pubb:game/run
# 再次执行 = 强制重开（进行中的对局会先被中止）。
# 想在半路停掉： /function pubb:game/stop
# 想看现在跑到哪了： /function pubb:game/status
# ============================================================
execute if score state br_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state cp_state matches 1.. run return 0
function pubb:game/stop
# 跳过大厅时也得清一次：击杀信息 / 伤害追溯的累计不能带着上一局的数进新局
scoreboard players reset @a kf_attacker
tag @a remove kf_hurt
tag @a remove kf_recent_killer
scoreboard players reset @a kf_recent_k
function trace:reset
# 伤害追溯的文案来源重指回 PUBB（战桥开局会把它指到 bridge:trace）
function pubb:trace_adapt/load
# 建图期间把人放到准备区，避免被清空/填充波及
function pubb:lobby/tp
setworldspawn -361 92 -307
scoreboard players set state rims_game 1
# 一键开局按设计跳过大厅倒计时：入场由 mapgen/done（mg_autostart=1）负责，flow 的兜底被 mg_autostart 挡住
scoreboard players set lobby_time rims_game 0
# 清掉上一局的就绪标记与等待计数：否则「开场保险」会在建图途中的状态 2 提前入场
scoreboard players set #map_ready rims_game 0
scoreboard players set #wait_extra rims_game 0
function pubb:mapgen/all
scoreboard players set mg_autostart mapgen 1
scoreboard players set state rims_game 2
