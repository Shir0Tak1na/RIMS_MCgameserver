# @s = 玩家：把 trace_out（×100）拆成显示用的整数段与十分位
scoreboard players operation @s rk_i = @s trace_out
scoreboard players operation @s rk_i /= #100 rims_dmg
scoreboard players operation @s rk_t = @s trace_out
scoreboard players operation @s rk_t %= #100 rims_dmg
scoreboard players operation @s rk_t /= #10 rims_dmg
