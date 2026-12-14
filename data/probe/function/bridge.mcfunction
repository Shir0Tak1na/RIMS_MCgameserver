# 战桥探针：状态 / 就绪 / 比分 / 场地完整性
scoreboard objectives add probe dummy
tellraw @s [{"text":"── 战桥 ──","color":"red"}]
tellraw @s [{"text":"state ","color":"gray"},{"score":{"name":"state","objective":"br_state"}},{"text":"  #ready ","color":"gray"},{"score":{"name":"#ready","objective":"br_tmp"}},{"text":"  #build_wait ","color":"gray"},{"score":{"name":"#build_wait","objective":"br_tmp"}},{"text":"  #countdown ","color":"gray"},{"score":{"name":"#countdown","objective":"br_tmp"}},{"text":"  #lock ","color":"gray"},{"score":{"name":"#lock","objective":"br_tmp"}}]
tellraw @s [{"text":"比分 红 ","color":"gray"},{"score":{"name":"红队","objective":"br_score"}},{"text":" : 蓝 ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}},{"text":"  目标 ","color":"gray"},{"score":{"name":"target_goals","objective":"br_cfg"}},{"text":"  timer ","color":"gray"},{"score":{"name":"timer","objective":"br_time"}}]
execute store result score #r probe run execute if entity @a[tag=br_red]
execute store result score #b probe run execute if entity @a[tag=br_blue]
tellraw @s [{"text":"在线 红 ","color":"gray"},{"score":{"name":"#r","objective":"probe"}},{"text":"  蓝 ","color":"gray"},{"score":{"name":"#b","objective":"probe"}}]
execute in bridge:arena if block 0 80 -22 minecraft:red_concrete run tellraw @s [{"text":"红桥段：在位","color":"green"}]
execute in bridge:arena unless block 0 80 -22 minecraft:red_concrete run tellraw @s [{"text":"红桥段：缺失（场地没建 / 建错位）","color":"red"}]
execute in bridge:arena if block 0 80 3 minecraft:light_blue_concrete run tellraw @s [{"text":"蓝桥段：在位","color":"green"}]
execute in bridge:arena unless block 0 80 3 minecraft:light_blue_concrete run tellraw @s [{"text":"蓝桥段：缺失","color":"red"}]
execute in bridge:arena if block 0 80 234 minecraft:red_concrete run tellraw @s [{"text":"备份区：有快照","color":"green"}]
execute in bridge:arena unless block 0 80 234 minecraft:red_concrete run tellraw @s [{"text":"备份区：空的（restore 会把场地抹平）","color":"red"}]
