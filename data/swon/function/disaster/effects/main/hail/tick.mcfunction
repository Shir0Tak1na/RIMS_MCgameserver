execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 if score #event_clock swon_tmp matches 0 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 2 if score #event_clock swon_tmp matches 0 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 2 if score #event_clock swon_tmp matches 10 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 3.. if score #event_clock swon_tmp matches 0 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 3.. if score #event_clock swon_tmp matches 5 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 3.. if score #event_clock swon_tmp matches 10 run function swon:disaster/effects/main/hail/drop
execute if score #event_tier swon_tmp matches 3.. if score #event_clock swon_tmp matches 15 run function swon:disaster/effects/main/hail/drop
tag @e[tag=swon_hail_wait] add swon_hail_impact
execute as @e[tag=swon_hail_impact] at @s run function swon:disaster/effects/main/hail/impact
kill @e[tag=swon_hail_impact]
# 长引信仅作超时兜底；真正落地时强制缩短到 1 tick，随后统一记录落点，下一 tick 再覆冰雪
execute as @e[tag=swon_hail,nbt={OnGround:1b}] run data modify entity @s fuse set value 1
execute as @e[tag=swon_hail,nbt={fuse:1}] at @s run summon minecraft:marker ~ ~ ~ {Tags:["swon_hail_wait"]}
