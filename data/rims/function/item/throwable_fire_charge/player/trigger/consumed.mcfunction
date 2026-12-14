# 爆炸威力：power 3（原版火焰弹为 1；上一版是 4，本次 −1）
# 威力越大，爆炸半径与击退都越强
# `fireball` = LargeFireball，26.3 的实际 NBT 键仍是 ExplosionPower（camelCase）；
#   explosion_power 是同义保险键，两个一起写，万一将来改名不用再翻代码
data modify storage generic:data arg.nbt set value {ExplosionPower:3,explosion_power:3}
data modify storage generic:data arg.nbt.Owner set from entity @s UUID

data modify storage generic:data arg.id set value "fireball"

# 方向：走公共工具（两端都以脚下为基准，天然没有 RPG 那种 1.62 视高误差）
execute positioned ^ ^ ^1 run function rims:util/summon/projectile/shoot_in_direction with storage generic:data arg
