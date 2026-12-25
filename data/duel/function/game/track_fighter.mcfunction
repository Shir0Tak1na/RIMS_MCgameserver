# 每 tick 追踪单个选手：更新坐标 Y 与正血量增量（回复血量，单位 0.1 HP）
# 若本 tick 已触发死亡（immediate_respawn 会把血量重置回 20），跳过回血累计以免误算复活满血。
execute store result score @s duel_py run data get entity @s Pos[1] 1
execute unless score @s duel_death matches 0 run return 0
execute store result score #hp_now duel_tmp run data get entity @s Health 10
scoreboard players operation #hp_delta duel_tmp = #hp_now duel_tmp
scoreboard players operation #hp_delta duel_tmp -= @s duel_hp_last
execute if score #hp_delta duel_tmp matches 1.. run scoreboard players operation @s duel_heal += #hp_delta duel_tmp
scoreboard players operation @s duel_hp_last = #hp_now duel_tmp
