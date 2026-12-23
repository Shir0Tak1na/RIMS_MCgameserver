# 环境探针：三个场地维度是否在位、边界多大、调用者在哪个维度
scoreboard objectives add probe dummy
function rims:dim/where

# PUBB
execute in pubb:arena if block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[PUBB] 维度在位（y-64 有基岩）","color":"green"}]
execute in pubb:arena unless block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[PUBB] 维度缺失或地形被改：y-64 不是基岩","color":"red"}]
execute in pubb:arena if block 0 64 0 minecraft:water run tellraw @s [{"text":"[PUBB] 水面在 y64","color":"green"}]
execute store result score #wb probe run execute in pubb:arena run worldborder get
tellraw @s [{"text":"[PUBB] 边界直径 ","color":"gray"},{"score":{"name":"#wb","objective":"probe"}}]

# 战桥
execute in bridge:arena if block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[战桥] 维度在位（y-64 有基岩）","color":"green"}]
execute in bridge:arena unless block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[战桥] 维度缺失或地形被改：y-64 不是基岩","color":"red"}]
execute in bridge:arena if block 0 64 0 minecraft:water run tellraw @s [{"text":"[战桥] 水面在 y64","color":"green"}]
execute store result score #wb probe run execute in bridge:arena run worldborder get
tellraw @s [{"text":"[战桥] 边界直径 ","color":"gray"},{"score":{"name":"#wb","objective":"probe"}}]

# 色盲派对
execute in colorparty:arena if block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[派对] 维度在位（y-64 有基岩）","color":"green"}]
execute in colorparty:arena unless block 0 -64 0 minecraft:bedrock run tellraw @s [{"text":"[派对] 维度缺失或地形被改：y-64 不是基岩","color":"red"}]
execute in colorparty:arena if block 0 64 0 minecraft:water run tellraw @s [{"text":"[派对] 水面在 y64","color":"green"}]
execute store result score #wb probe run execute in colorparty:arena run worldborder get
tellraw @s [{"text":"[派对] 边界直径 ","color":"gray"},{"score":{"name":"#wb","objective":"probe"}}]

# 天弃之子：纯虚空维度，场地占用中心 239×239 区域，世界边界半径 512
execute store success score #swon_dim probe run execute in swon:arena run worldborder get
execute if score #swon_dim probe matches 1 run tellraw @s [{"text":"[天弃之子] 维度在位（swon:arena）","color":"green"}]
execute unless score #swon_dim probe matches 1 run tellraw @s [{"text":"[天弃之子] 维度未注册","color":"red"}]
execute store result score #wb probe run execute in swon:arena run worldborder get
tellraw @s [{"text":"[天弃之子] 边界直径 ","color":"gray"},{"score":{"name":"#wb","objective":"probe"}},{"text":"（目标 1024）","color":"gray"}]
