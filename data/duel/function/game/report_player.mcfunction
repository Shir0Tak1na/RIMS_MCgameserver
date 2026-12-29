# 格式化单个在线选手（@s）的造成伤害与回复血量并播报
# trace_out 为 0.01 HP 单位，先除以 10 得到 0.1 HP 单位的 #d10，再拆成一位整数和一位小数；duel_heal 本身已是 0.1 HP 单位。
scoreboard players set #10 duel_tmp 10
scoreboard players operation #d10 duel_tmp = @s trace_out
scoreboard players operation #d10 duel_tmp /= #10 duel_tmp
scoreboard players operation #d_int duel_tmp = #d10 duel_tmp
scoreboard players operation #d_int duel_tmp /= #10 duel_tmp
scoreboard players operation #d_dec duel_tmp = #d10 duel_tmp
scoreboard players operation #d_dec duel_tmp %= #10 duel_tmp
scoreboard players operation #h_int duel_tmp = @s duel_heal
scoreboard players operation #h_int duel_tmp /= #10 duel_tmp
scoreboard players operation #h_dec duel_tmp = @s duel_heal
scoreboard players operation #h_dec duel_tmp %= #10 duel_tmp
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@s","color":"white"},{"text":"  造成伤害 ","color":"gray"},{"score":{"name":"#d_int","objective":"duel_tmp"},"color":"red"},{"text":".","color":"red"},{"score":{"name":"#d_dec","objective":"duel_tmp"},"color":"red"},{"text":"  |  回复血量 ","color":"gray"},{"score":{"name":"#h_int","objective":"duel_tmp"},"color":"green"},{"text":".","color":"green"},{"score":{"name":"#h_dec","objective":"duel_tmp"},"color":"green"}]
