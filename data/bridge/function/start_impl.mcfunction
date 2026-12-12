# 开始战桥：自动分队并进入准备
execute if score state cp_state matches 1.. run tellraw @s {"text":"[战桥] 色盲派对正在进行，先执行 colorparty:stop。","color":"red"}
execute if score state cp_state matches 1.. run return 0
execute if score state rims_game matches 1.. run tellraw @s {"text":"[战桥] RIMS 对局正在进行，先结束对局。","color":"red"}
execute if score state rims_game matches 1.. run return 0
execute if score state br_state matches 1.. run tellraw @s {"text":"[战桥] 战桥已经在运行，先执行 bridge:stop。","color":"red"}
execute if score state br_state matches 1.. run return 0

scoreboard players set #solo br_tmp 0
execute if score #test br_tmp matches 1 run scoreboard players set #solo br_tmp 1
scoreboard players set #n br_tmp 0
execute as @a[gamemode=!spectator] run scoreboard players add #n br_tmp 1
execute if score #n br_tmp matches 0 run tellraw @s {"text":"[战桥] 没有可参赛玩家。","color":"red"}
execute if score #n br_tmp matches 0 run return 0
execute if score #n br_tmp matches 1 if score #test br_tmp matches 0 run tellraw @s {"text":"[战桥] 至少需要 2 名玩家；单人测试用 bridge:start/test。","color":"red"}
execute if score #n br_tmp matches 1 if score #test br_tmp matches 0 run return 0

scoreboard players set #side br_tmp 0
execute as @a[gamemode=!spectator,tag=!br_red,tag=!br_blue] run function bridge:join/auto
function bridge:game/balance
function bridge:game/prepare
