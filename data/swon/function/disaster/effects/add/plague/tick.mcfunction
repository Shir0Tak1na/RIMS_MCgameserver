# 先传染，再给所有缺少剧毒效果的带毒者补一次长效剧毒
# 不能逐 tick 重置效果时长：剧毒 I 按 25 tick 周期结算，反复重置会永远到不了伤害周期
execute as @a[tag=swon_alive,tag=swon_plague_carrier] at @s run tag @a[tag=swon_alive,distance=..2] add swon_plague_carrier
execute as @a[tag=swon_alive,tag=swon_plague_carrier] unless data entity @s active_effects[{id:"minecraft:poison"}] run effect give @s minecraft:poison 60 0 true
