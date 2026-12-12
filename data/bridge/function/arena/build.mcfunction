# 手工地图：build 不再生成方块，只负责「清缓冲层 → 拍快照 → 标记就绪」
# 旧的红蓝混凝土生成器已移到 _disabled/functions/bridge/arena/build_legacy.mcfunction
# 战场：x -870..-834 / y 64..98 / z -311..-199；备份：同 x/z，y 100..134；缓冲：y 99
execute in minecraft:overworld run fill -870 99 -311 -834 99 -199 minecraft:air
execute in minecraft:overworld run function bridge:arena/snapshot
scoreboard players set #ready br_tmp 1
tellraw @s {"text":"[战桥] 已按当前现场建立备份（-870 64 -311 ~ -834 98 -199 → y100..134）。","color":"green"}
