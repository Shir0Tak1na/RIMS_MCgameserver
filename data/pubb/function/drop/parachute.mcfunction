# 单人：低于 150 格自动给缓降，避免不开鞘翅直接摔死
# 选择器不支持 y=..150 这种范围写法，只能读 Pos[1] 再比
execute store result score #py rims_drop run data get entity @s Pos[1]
execute if score #py rims_drop matches ..150 run effect give @s minecraft:slow_falling 5 0 true
