execute if score state br_state matches 1.. run tellraw @s {"text":"[色盲派对] 战桥正在进行，先执行 bridge:stop。","color":"red"}
execute if score state br_state matches 1.. run return 0
execute if score state rims_game matches 1.. run tellraw @s {"text":"[色盲派对] RIMS 对局正在进行，先结束对局。","color":"red"}
execute if score state rims_game matches 1.. run return 0
execute if score state cp_state matches 1.. run tellraw @s {"text":"[色盲派对] 已经在运行，先执行 colorparty:stop。","color":"red"}
execute if score state cp_state matches 1.. run return 0

scoreboard players set #n cp_tmp 0
execute as @a[gamemode=!spectator] run scoreboard players add #n cp_tmp 1
execute if score #n cp_tmp matches 0 run tellraw @s {"text":"[色盲派对] 没有可参赛玩家。","color":"red"}
execute if score #n cp_tmp matches 0 run return 0
# 同 bridge：测试标记可能没有分数，用 unless 判断
execute if score #n cp_tmp matches 1 unless score #test cp_tmp matches 1 run tellraw @s {"text":"[色盲派对] 至少需要 2 名玩家；单人测试用 colorparty:start/test。","color":"red"}
execute if score #n cp_tmp matches 1 unless score #test cp_tmp matches 1 run return 0
function colorparty:game/prepare
