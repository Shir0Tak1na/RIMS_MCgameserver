# @s = 本轮被比较的人：给所有「承伤比我低」的玩家各 +1
scoreboard players operation #q trace_vals = @s trace_in
execute as @a[tag=pubb_ranked] if score @s trace_in < #q trace_vals run scoreboard players add @s rk 1
