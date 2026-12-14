# 死亡尸体箱：单个箱子 27 格；装不下的部分直接掉在箱子上面
execute in pubb:arena run setblock ~ ~ ~ minecraft:chest
# 箱子没放成（虚空/边界）就一格都不复制、也不清包，避免物品丢失
execute if block ~ ~ ~ minecraft:chest run data merge block ~ ~ ~ {CustomName:{text:"尸体箱",color:"#ff6b6b",bold:true}}
execute if block ~ ~ ~ minecraft:chest run function pubb:death/copy
execute if block ~ ~ ~ minecraft:chest run function pubb:death/drop
execute if block ~ ~ ~ minecraft:chest run clear @s
scoreboard players operation @s rims_death_last = @s rims_death
