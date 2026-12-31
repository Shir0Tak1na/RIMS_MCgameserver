# 宏：Y=320 投放一颗恶魂火球（爆炸威力 3；与实体 NBT 保持一致，旧宏 summon.mcfunction 已删除）
$execute in pubb:arena run summon minecraft:fireball $(x).5 320 $(z).5 {ExplosionPower:3,explosion_power:3,power:[0.0d,-1.2d,0.0d],Motion:[0.0d,-1.2d,0.0d],Glowing:1b,Team:"bomb_glow",Tags:["rims_bomb"]}
