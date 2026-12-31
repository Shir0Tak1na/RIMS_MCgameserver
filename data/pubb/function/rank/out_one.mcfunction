# @s = 本轮被比较的人：给所有「输出比我低」的玩家各 +1（最终每人得分 = 比他高的人数 = 名次）
scoreboard players operation #q trace_vals = @s trace_out
execute as @a[tag=pubb_ranked] if score @s trace_out < #q trace_vals run scoreboard players add @s rk 1
