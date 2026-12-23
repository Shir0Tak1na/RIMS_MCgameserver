# 以下都在 swon:arena 上下文里执行（由 reset_world 显式 execute in swon:arena 调进来）
effect clear @a[tag=swon_participant] minecraft:hunger
effect clear @a[tag=swon_participant] minecraft:slowness
effect clear @a[tag=swon_participant] minecraft:blindness
effect clear @a[tag=swon_participant] minecraft:darkness
effect clear @a[tag=swon_participant] minecraft:poison
effect clear @a[tag=swon_participant] minecraft:levitation
effect clear @a[tag=swon_participant] minecraft:resistance
effect clear @a[tag=swon_participant] minecraft:speed
execute as @a[tag=swon_participant] run attribute @s minecraft:gravity base set 0.08
time set day
kill @e[tag=swon_disaster_mob]
kill @e[tag=swon_meteor]
kill @e[tag=swon_hail]
kill @e[tag=swon_hot_bomb]
kill @e[tag=swon_carnival]
kill @e[tag=swon_final]
tag @a remove swon_plague_carrier
tag @a remove swon_hunter
tag @a remove swon_drought_immune
tag @a remove swon_link_guard
team leave @a[tag=swon_participant]
team remove swon_alliance
team remove swon_peace
team remove swon_hail
