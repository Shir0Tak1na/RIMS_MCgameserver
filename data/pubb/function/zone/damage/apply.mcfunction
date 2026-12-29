# zone_hit 仅用于让 killfeed 区分毒圈伤害与真实虚空伤害（/damage 期间同步触发 advancement）
tag @s add zone_hit
$damage @s $(amount) minecraft:out_of_world
tag @s remove zone_hit
