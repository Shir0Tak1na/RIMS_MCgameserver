advancement revoke @s only swon:trace/hurt
execute if dimension swon:arena run scoreboard players set @s swon_hurt 1
# 换心链接要同步环境与玩家造成的伤害；先缓存血量和吸收层变化，避免 trace:hurt 刷新快照后丢掉本次数值。
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #link_amount swon_tmp = @s trace_hp
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] store result score #link_hp_now swon_tmp run data get entity @s Health 100
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #link_amount swon_tmp -= #link_hp_now swon_tmp
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #link_absorb swon_tmp = @s trace_ab
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] store result score #link_ab_now swon_tmp run data get entity @s AbsorptionAmount 100
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #link_absorb swon_tmp -= #link_ab_now swon_tmp
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #link_amount swon_tmp += #link_absorb swon_tmp
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] if score #link_amount swon_tmp matches ..-1 run scoreboard players set #link_amount swon_tmp 0
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] run scoreboard players operation #swon_victim swon_id = @s trace_id
# 归因窗口：2 tick 内算「刚挨打」，只给未由换心链接复制的场上幸存者。
execute if dimension swon:arena if entity @s[tag=swon_alive,tag=!swon_link_guard] run tag @s add swon_hit_recv
execute if dimension swon:arena if entity @s[tag=swon_alive,tag=!swon_link_guard] run scoreboard players set @s swon_hit 2
execute if dimension swon:arena run function trace:hurt
# 快照法没算出来（trace_hp 缺失/被治疗抹平）时，用本 tick 的伤害累计兜底
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] if score #link_amount swon_tmp matches ..0 run scoreboard players operation #link_amount swon_tmp = @s trace_pend
# 只有直接伤害灾害的实际受击者显示提示；换心复制伤害仍归属于换心链接
execute if dimension swon:arena if entity @s[tag=swon_alive,tag=!swon_link_guard] if score #event_running swon_tmp matches 1 if data storage swon:runtime current{ab_hit:1} run function swon:ui/actionbar_hit with storage swon:runtime current
execute if dimension swon:arena if data storage swon:runtime active[{id:"add/heart_link"}] unless entity @s[tag=swon_link_guard] if score #link_amount swon_tmp matches 1.. run function swon:disaster/player_attack/sync_damage
