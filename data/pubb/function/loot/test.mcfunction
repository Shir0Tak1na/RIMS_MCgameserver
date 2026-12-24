# 测试用：在面前一字摆开三个起始档测试箱；每档起抽的每一次 roll 各自判升档。
# 用法： /function pubb:loot/test
# 箱子里的战利品是"首次打开时"生成的，砸掉重放会重新抽一次。
execute at @s run setblock ^-1 ^ ^3 minecraft:barrel{LootTable:"pubb:draw/rare"}
execute at @s run setblock ^ ^ ^3 minecraft:barrel{LootTable:"pubb:draw/epic"}
execute at @s run setblock ^1 ^ ^3 minecraft:barrel{LootTable:"pubb:draw/legendary"}
tellraw @s {"text":"[Loot] 面前摆好了 3 个测试起始档箱：左 RARE / 中 EPIC / 右 LEGENDARY（每次抽取独立判定升档，rare 起抽可连升）。","color":"green"}
