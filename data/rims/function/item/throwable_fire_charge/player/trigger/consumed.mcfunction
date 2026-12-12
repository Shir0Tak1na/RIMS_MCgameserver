# 爆炸威力：power 4（原版火焰弹为 1），同时写新旧两个 NBT 键名
# 威力越大，爆炸半径与击退都越强
data modify storage generic:data arg.nbt set value {ExplosionPower:4,explosion_power:4}
data modify storage generic:data arg.nbt.Owner set from entity @s UUID

data modify storage generic:data arg.id set value "fireball"


execute positioned ^ ^ ^1 run function rims:util/summon/projectile/shoot_in_direction with storage generic:data arg
