# 挖掉 endfield 那一格的地下（y 65..97，endfield 底面 98 与水面 64 都不动），坐标钳制在场地内
execute in pubb:arena run forceload add -120 -120 119 119
scoreboard players set #pits mapgen 0
execute in pubb:arena run execute as @e[type=armor_stand,tag=endfield_pit] run scoreboard players add #pits mapgen 1
execute in pubb:arena run execute as @e[type=armor_stand,tag=endfield_pit] run function pubb:mapgen/carve_one
# 用完立刻清标记：否则会残留到下一次甚至下一局，导致到处挖坑
execute in pubb:arena run kill @e[type=armor_stand,tag=endfield_pit]
execute in pubb:arena run forceload remove -120 -120 119 119
# 把本轮令牌钉进「待完成」槽，done 会拿它和 mg_gen 对比
scoreboard players operation mg_gen_pending mapgen = mg_gen mapgen
schedule function pubb:mapgen/done 200t
