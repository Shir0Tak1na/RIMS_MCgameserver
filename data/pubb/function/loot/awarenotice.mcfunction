# 循环头：每 tick 扣 1，w_mod = warn_time % 100，用于每 5 秒放一次烟花
scoreboard players remove warn_time drop_info 1
scoreboard players operation w_mod drop_info = warn_time drop_info
scoreboard players operation w_mod drop_info %= #100 drop_info
execute if score w_mod drop_info matches 0 if score warn_time drop_info matches 1.. run function pubb:loot/firework
# 循环尾
execute if score warn_time drop_info matches 1..600 run schedule function pubb:loot/awarenotice 1t
# 归零后收尾（放在最后，避免已经把计分板删掉还继续引用）
execute if score warn_time drop_info matches 0 run function pubb:loot/reset
