# 受理钩子（战桥，由 rims:plan 调用）：人数门槛 → 分队 → prepare（state 1 建场）
# 互斥（PUBB / 派对 / 天弃之子 / 战桥自己）已由 rims:plan/taken 统一判定，这里不再重复。
# 参赛人数只数生存/冒险：创造模式视为观众，不计入人数门槛、也不自动分队
execute if score plan_mode rims_plan matches 1 run function bridge:plan/admit_signup
execute if score plan_mode rims_plan matches 1 run return 0
scoreboard players set #n br_tmp 0
execute as @a[gamemode=survival] run scoreboard players add #n br_tmp 1
execute as @a[gamemode=adventure] run scoreboard players add #n br_tmp 1
execute if score #n br_tmp matches 0 run tellraw @s {"text":"[战桥] 没有可参赛玩家（创造 / 旁观算观众）。","color":"red"}
execute if score #n br_tmp matches 0 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0
# 人数门槛 min_players（默认 2；调成 1 就允许单人开局，不必再用 start/test）
# #test 只该在 start/test 期间为 1；对「还没有分数」的目标 matches 0 恒假，所以守卫一律写成 unless ... matches 1
execute if score #n br_tmp < min_players br_cfg unless score #test br_tmp matches 1 run tellraw @s {"text":"[战桥] 至少需要 ","color":"red","extra":[{"score":{"name":"min_players","objective":"br_cfg"}},{"text":" 名玩家（创造 / 旁观算观众）；单人测试用 bridge:start/test，或把 min_players 调成 1。","color":"red"}]}
execute if score #n br_tmp < min_players br_cfg unless score #test br_tmp matches 1 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0

# 分队：没队标的人补进「人少的那队」（任何人数都不会 0:N），auto_balance=1 时再拉平到差 <= 1
tag @a remove br_candidate
execute as @a[gamemode=survival] run tag @s add br_candidate
execute as @a[gamemode=adventure] run tag @s add br_candidate
function bridge:game/split
tellraw @a {"text":"[战桥] 分队完成：红 ","color":"gold","extra":[{"score":{"name":"#r","objective":"br_tmp"}},{"text":" 人 / 蓝 ","color":"gold"},{"score":{"name":"#b","objective":"br_tmp"}},{"text":" 人。","color":"gold"}]}
function bridge:plan/lobby
function bridge:game/prepare
