# @s = 参赛者：开局/返场时把玩家状态复位（对齐 PUBB 的开局重置，基础生命 50）
# 生命 / 吸收 / 饥饿 / 饱和 / 疲劳 / 着火 / 氧气 / 经验 / 摔落距离 / 药水 / 被灾害改过的属性
# 基础生命上限对齐 PUBB：50（修饰符仍可叠加）
attribute @s minecraft:max_health base set 50
# 先清药水：健康提升/吸收被清掉后，上限与当前血量要按最终状态重算
effect clear @s
execute store result entity @s Health float 1 run attribute @s minecraft:max_health get
# 再兜一次瞬间治疗：26.3 里直接写 Health 偶尔会被客户端/服务端的血量同步覆盖，instant_health 是 PUBB 验证过的回满方式
effect give @s minecraft:instant_health 1 20 true
data modify entity @s AbsorptionAmount set value 0.0f
data modify entity @s foodLevel set value 20
data modify entity @s foodSaturationLevel set value 20.0f
data modify entity @s foodExhaustionLevel set value 0.0f
data modify entity @s foodTickTimer set value 0
# 26.3 里直接写 foodLevel 偶尔会被饥饿/饱和同步盖掉；用饱和效果再兜一次（PUBB 的 drop/launch 也这么做）
effect give @s minecraft:saturation 1 0 true
data modify entity @s fire set value 0s
data modify entity @s Air set value 300s
data modify entity @s XpLevel set value 0
data modify entity @s XpP set value 0.0f
data modify entity @s XpTotal set value 0
data modify entity @s fall_distance set value 0.0d
scoreboard players set @s swon_ext_use 0
attribute @s minecraft:gravity base set 0.08
attribute @s minecraft:jump_strength base set 0.42
