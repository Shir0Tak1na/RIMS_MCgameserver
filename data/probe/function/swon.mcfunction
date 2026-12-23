scoreboard objectives add probe dummy
tellraw @s [{"text":"── 天弃之子诊断 ──","color":"dark_aqua"}]
tellraw @s [{"text":"状态：","color":"gray"},{"score":{"name":"#state","objective":"swon_state"}},{"text":"  阶段：","color":"gray"},{"score":{"name":"#phase","objective":"swon_phase"}},{"text":"  剩余 tick：","color":"gray"},{"score":{"name":"#timer","objective":"swon_timer"}}]
execute if score #state swon_state matches 6 run tellraw @s [{"text":"报名中：剩余 ","color":"gold"},{"score":{"name":"#lobby_sec","objective":"swon_tmp"}},{"text":" 秒，已报名 ","color":"gold"},{"score":{"name":"#lobby_n","objective":"swon_tmp"}},{"text":" 人","color":"gold"}]
scoreboard players set #swon_alive probe 0
execute as @a[tag=swon_alive] at @s if dimension swon:arena run scoreboard players add #swon_alive probe 1
tellraw @s [{"text":"存活人数：","color":"gray"},{"score":{"name":"#swon_alive","objective":"probe"}}]
# 场地建成：中心 (119.5,119.5) 有没有可站立面（虚空 = 场地图还没铺；发车会自动铺 15×15 临时石台）
execute in swon:arena positioned 119.5 319 119.5 positioned over motion_blocking_no_leaves unless block ~ ~-1 ~ minecraft:air unless block ~ ~-1 ~ minecraft:void_air run tellraw @s [{"text":"[场地] 中心有落脚面（场地图已在位或临时石台已铺）","color":"green"}]
execute in swon:arena positioned 119.5 319 119.5 positioned over motion_blocking_no_leaves if block ~ ~-1 ~ minecraft:void_air run tellraw @s [{"text":"[场地] 中心是虚空：场地图还没铺，发车会先铺 15×15 临时石台","color":"yellow"}]
# 残留事件实体：清场后应为 0（灾害拥有专用标签，cleanup_all 只清自己那批）
tellraw @s [{"text":"状态：","color":"gray"},{"score":{"name":"#state","objective":"swon_state"}},{"text":"  solo：","color":"gray"},{"score":{"name":"#solo","objective":"swon_tmp"}},{"text":"  存活：","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":"  场里参赛：","color":"gray"},{"score":{"name":"#participants","objective":"swon_tmp"}},{"text":"  地图脏：","color":"gray"},{"score":{"name":"#map_dirty","objective":"swon_map"}}]
tellraw @s [{"text":"计划条数：","color":"gray"},{"score":{"name":"#plan_count","objective":"swon_tmp"}},{"text":"  活跃事件：","color":"gray"},{"score":{"name":"#event_count","objective":"swon_tmp"}},{"text":"  阶段计时：","color":"gray"},{"score":{"name":"#timer","objective":"swon_timer"}},{"text":" / 兜底计数 ","color":"dark_gray"},{"score":{"name":"#phase_tick","objective":"swon_tmp"}}]
scoreboard players set #swon_leak probe 0
execute as @e[tag=swon_disaster_mob] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_meteor] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_hail] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_carnival_drop] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_hurricane] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_earthquake] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
execute as @e[tag=swon_hot_bomb] at @s if dimension swon:arena run scoreboard players add #swon_leak probe 1
tellraw @s [{"text":"残留事件实体：","color":"gray"},{"score":{"name":"#swon_leak","objective":"probe"}},{"text":"（清场后应为 0）","color":"dark_gray"}]
tellraw @s [{"text":"配置：","color":"gray"}]
function swon:cfg/dump
