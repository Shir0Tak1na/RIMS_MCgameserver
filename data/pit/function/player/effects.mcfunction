# 迅捷 II 提高移动速度；跳跃提升 III 让玩家能逐级跳上两格高的环形平台；饱和避免饿死，生命祝福随转生阶数提高。
effect clear @s minecraft:health_boost
effect give @s minecraft:speed infinite 1 true
effect give @s minecraft:jump_boost infinite 2 true
effect give @s minecraft:saturation infinite 0 true
execute if score @s pit_prestige matches 1..4 run effect give @s minecraft:health_boost infinite 0 true
execute if score @s pit_prestige matches 5..9 run effect give @s minecraft:health_boost infinite 1 true
execute if score @s pit_prestige matches 10.. run effect give @s minecraft:health_boost infinite 2 true
