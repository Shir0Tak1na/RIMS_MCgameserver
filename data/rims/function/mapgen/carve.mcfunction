# 挖掉 endfield 那一格的地下（y 65 ~ 100），坐标钳制在场地内
forceload add -239 -239 0 0
scoreboard players set #pits mapgen 0
execute as @e[type=armor_stand,tag=endfield_pit] run scoreboard players add #pits mapgen 1
execute as @e[type=armor_stand,tag=endfield_pit] run function rims:mapgen/carve_one
# 用完立刻清标记：否则会残留到下一次甚至下一局，导致到处挖坑
kill @e[type=armor_stand,tag=endfield_pit]
forceload remove -239 -239 0 0
# 把本轮令牌钉进「待完成」槽，done 会拿它和 mg_gen 对比
scoreboard players operation mg_gen_pending mapgen = mg_gen mapgen
schedule function rims:mapgen/done 200t
