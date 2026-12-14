# 开始战桥：自动分队并进入准备
execute if score state cp_state matches 1.. run tellraw @s {"text":"[战桥] 色盲派对正在进行，先执行 colorparty:stop。","color":"red"}
execute if score state cp_state matches 1.. run return 0
execute if score state rims_game matches 1.. run tellraw @s {"text":"[战桥] RIMS 对局正在进行，先结束对局。","color":"red"}
execute if score state rims_game matches 1.. run return 0
execute if score state br_state matches 1.. run tellraw @s {"text":"[战桥] 战桥已经在运行，先执行 bridge:stop。","color":"red"}
execute if score state br_state matches 1.. run return 0

# 参赛人数只数生存/冒险：创造模式视为观众，不计入人数门槛、也不自动分队
scoreboard players set #n br_tmp 0
execute as @a[gamemode=survival] run scoreboard players add #n br_tmp 1
execute as @a[gamemode=adventure] run scoreboard players add #n br_tmp 1
execute if score #n br_tmp matches 0 run tellraw @s {"text":"[战桥] 没有可参赛玩家（创造 / 旁观算观众）。","color":"red"}
execute if score #n br_tmp matches 0 run return 0
# 人数门槛 min_players（默认 2；调成 1 就允许单人开局，不必再用 start/test）
# #test 只该在 start/test 期间为 1；对「还没有分数」的目标 matches 0 恒假，所以守卫一律写成 unless ... matches 1
execute if score #n br_tmp < min_players br_cfg unless score #test br_tmp matches 1 run tellraw @s {"text":"[战桥] 至少需要 ","color":"red","extra":[{"score":{"name":"min_players","objective":"br_cfg"}},{"text":" 名玩家（创造 / 旁观算观众）；单人测试用 bridge:start/test，或把 min_players 调成 1。","color":"red"}]}
execute if score #n br_tmp < min_players br_cfg unless score #test br_tmp matches 1 run return 0

# 分队：没队标的人补进「人少的那队」（任何人数都不会 0:N），auto_balance=1 时再拉平到差 <= 1
function bridge:game/split
tellraw @a {"text":"[战桥] 分队完成：红 ","color":"gold","extra":[{"score":{"name":"#r","objective":"br_tmp"}},{"text":" 人 / 蓝 ","color":"gold"},{"score":{"name":"#b","objective":"br_tmp"}},{"text":" 人。","color":"gold"}]}
function bridge:game/prepare
