# 测试用：在面前一字摆开三个测试箱，靠近开箱就能看抽取结果
# 用法： /function opencase:loot/test
# 箱子里的战利品是"首次打开时"生成的，砸掉重放会重新抽一次
execute at @s run setblock ^-1 ^ ^3 minecraft:barrel{LootTable:"opencase:poor"}
execute at @s run setblock ^ ^ ^3 minecraft:barrel{LootTable:"opencase:medium"}
execute at @s run setblock ^1 ^ ^3 minecraft:barrel{LootTable:"opencase:rich"}
tellraw @s {"text":"[Loot] 面前摆好了 3 个测试箱：左 poor / 中 medium / 右 rich。","color":"green"}
