# 受理钩子（PUBB）：清场 → 回等待区 → 清背包 → 追踪清零 → state 1
# 互斥与入场门槛由 rims:plan 统一负责；这里只管 PUBB 自己的受理动作。
# mode 1 = 大厅（要倒计时 + 清包），mode 2 = 直开（/game/run，不倒数）
function pubb:game/stop
# 击杀信息 / 伤害追溯的累计不能带着上一局的数进新局
scoreboard players reset @a kf_attacker
tag @a remove kf_hurt
tag @a remove kf_recent_killer
scoreboard players reset @a kf_recent_k
function trace:reset
# 伤害追溯的文案来源重指回 PUBB（战桥开局会把它指到 bridge:trace）
function pubb:trace_adapt/load
# 建图期间把人放到准备区，避免被清空 / 填充波及
function pubb:lobby/tp
setworldspawn -361 92 -307
scoreboard players set state rims_game 1
scoreboard players set #map_ready rims_game 0
scoreboard players set #wait_extra rims_game 0
scoreboard players set lobby_time rims_game 0
# 倒计时长度取 cfg_lobby（秒 → tick）；直开模式 req_ticks=0，不倒数
execute unless score #20 rims_cfg matches 20.. run scoreboard players set #20 rims_cfg 20
execute if score plan_mode rims_plan matches 1 if score cfg_lobby rims_cfg matches 1.. run scoreboard players operation plan_ticks rims_plan = cfg_lobby rims_cfg
execute if score plan_mode rims_plan matches 1 unless score cfg_lobby rims_cfg matches 1.. run scoreboard players set plan_ticks rims_plan 60
execute if score plan_mode rims_plan matches 1 run scoreboard players operation plan_ticks rims_plan *= #20 rims_cfg
execute if score plan_mode rims_plan matches 1 run scoreboard players operation lobby_time rims_game = plan_ticks rims_plan
# 进大厅就先清空背包与状态：只清参赛者（生存 / 冒险），创造与旁观是观众
execute if score plan_mode rims_plan matches 1 run execute in pubb:arena run execute as @a[gamemode=survival] run function pubb:game/lobby_clear
execute if score plan_mode rims_plan matches 1 run execute in pubb:arena run execute as @a[gamemode=adventure] run function pubb:game/lobby_clear
# 只把生存转成冒险；创造 / 旁观原样保留（入场时按观众处理）
execute if score plan_mode rims_plan matches 1 run execute in pubb:arena run gamemode adventure @a[gamemode=survival]
