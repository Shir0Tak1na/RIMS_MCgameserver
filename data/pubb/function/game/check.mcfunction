# 每 tick：淘汰检测 → 存活人数 → 胜负判定
# 只在 state 4..5（对局 / 终局）和 7（死斗）时被 flow 调用
execute in pubb:arena run execute as @a[tag=alive,scores={rims_death=1..}] run function pubb:game/eliminate

scoreboard players set alive rims_game 0
execute in pubb:arena run execute as @a[tag=alive] run scoreboard players add alive rims_game 1

# 全员阵亡：不看开局人数、也不等第一阶段，直接结束
# （否则单人测试 / 单人局里人死亡后对局会一直空转，只能手动 pubb:stop）
execute if score timer rims_game matches 200.. if score alive rims_game matches 0 run function pubb:game/draw

# 冠军判定：第一阶段真正开始后才允许；单人测试（#match_players<=1）不弹 VICTORY，避免开局就结算
execute unless score #match_live rims_game matches 1 run return 0
execute if score #match_players rims_game matches ..1 run return 0
execute if score timer rims_game matches 200.. if score alive rims_game matches 1 run function pubb:game/win
