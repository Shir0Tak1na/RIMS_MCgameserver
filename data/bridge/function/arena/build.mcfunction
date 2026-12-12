# 手工地图：build 不再生成方块，只负责「加载区块 → 拍快照 → 标记就绪」
# 旧的红蓝混凝土生成器已移到 _disabled/functions/bridge/arena/build_legacy.mcfunction
# 战场：x -870..-834 / y 64..98 / z -311..-199
# 备份：x -617..-581 / y 64..98 / z -262..-150（独立区域，与战场同尺寸）
execute in minecraft:overworld run function bridge:arena/forceload_on
execute in minecraft:overworld run function bridge:arena/snapshot
scoreboard players set #ready br_tmp 1
tellraw @s {"text":"[战桥] 已建立备份：-870 64 -311 ~ -834 98 -199 → -617 64 -262 ~ -581 98 -150。","color":"green"}
