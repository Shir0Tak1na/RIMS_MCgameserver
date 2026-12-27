# 天弃之子：公共状态初始化。比赛活动边界从地图直径 239 开始，空闲时使用 512 半径上限。
# keep_inventory / immediate_respawn 改由 rims:gamerule 在对局期间快照接管，加载时不再无条件改写服主设置。
scoreboard objectives add swon_state dummy
scoreboard objectives add swon_phase dummy
scoreboard objectives add swon_timer dummy
scoreboard objectives add swon_tmp dummy
scoreboard objectives add swon_id dummy
scoreboard objectives add swon_deaths deathCount
scoreboard objectives add swon_hurt dummy
scoreboard objectives add swon_drought dummy
scoreboard objectives add swon_move dummy
scoreboard objectives add swon_walk minecraft.custom:minecraft.walk_one_cm
scoreboard objectives add swon_sprint minecraft.custom:minecraft.sprint_one_cm
scoreboard objectives add swon_swim minecraft.custom:minecraft.swim_one_cm
scoreboard objectives add swon_fly minecraft.custom:minecraft.fly_one_cm
scoreboard objectives add swon_prev_walk dummy
scoreboard objectives add swon_prev_sprint dummy
scoreboard objectives add swon_prev_swim dummy
scoreboard objectives add swon_prev_fly dummy
scoreboard objectives add swon_cfg dummy "天弃之子配置"
scoreboard objectives add swon_cfg_guard dummy
scoreboard objectives add swon_life dummy
scoreboard objectives add swon_map dummy
scoreboard objectives add swon_hit dummy
scoreboard objectives add swon_att dummy
scoreboard objectives add swon_ab_cd dummy
scoreboard objectives add swon_hurricane dummy
scoreboard objectives add swon_life_water dummy
scoreboard objectives add swon_ext_use dummy

execute unless score #ready swon_cfg_guard matches 1 run function swon:cfg/default
execute unless data storage swon:runtime plan run data modify storage swon:runtime plan set value {}
execute unless data storage swon:runtime roll run data modify storage swon:runtime roll set value {}
execute unless data storage swon:runtime active run data modify storage swon:runtime active set value []
execute unless data storage swon:runtime layer run data modify storage swon:runtime layer set value {y:0}
# 老存档没有 cfg_transition（cfg/default 只在首次写）：补默认 10 秒；新值由 cfg/clamp 管范围 1..120
execute unless score cfg_transition swon_cfg matches 1.. run scoreboard players set cfg_transition swon_cfg 10
# 伤害追溯的原因文案（trace:data cfg.cause 指向这里）：默认「环境」
execute unless data storage swon:trace cause run data modify storage swon:trace cause set value "环境"
execute unless data storage swon:trace env run data modify storage swon:trace env set value "环境"
# 场地图就绪标记：老存档没有这个分数，先补 0，否则 "matches 0" 判不到、大厅不会建图
execute unless score #map_ready swon_map matches 0.. run scoreboard players set #map_ready swon_map 0
# 地图脏标记：1 = 需要重铺（开局/上一局结束时置 1，建完 arena/done 置 0）
execute unless score #map_dirty swon_map matches 0..1 run scoreboard players set #map_dirty swon_map 1
function swon:disaster/registry/load
scoreboard players set #20 swon_tmp 20
scoreboard players set #1 swon_tmp 1
scoreboard players set #23 swon_tmp 23
scoreboard players set #239 swon_tmp 239
scoreboard players set #120 swon_tmp 120
scoreboard players set #2 swon_tmp 2
scoreboard players set #60 swon_tmp 60
execute unless score #swon_waterline swon_tmp matches -64..319 run scoreboard players set #swon_waterline swon_tmp 64
execute unless score #swon_lava_base swon_tmp matches -64..319 run scoreboard players set #swon_lava_base swon_tmp -64
execute unless score #flood_y swon_tmp matches -64..319 run scoreboard players set #flood_y swon_tmp 64
execute unless score #lava_y swon_tmp matches -64..319 run scoreboard players set #lava_y swon_tmp -64
# 场地图沿用 PUBB 模块后地面在 y=106/107、地下填充从 65 起：旧的 64/-64 默认自动迁移到 107
execute if score #swon_waterline swon_tmp matches 64 run scoreboard players set #swon_waterline swon_tmp 107
execute if score #flood_y swon_tmp matches 64 run scoreboard players set #flood_y swon_tmp 107
# 2026-12-19：熔岩默认起点从 65 抬到 85。65 起每 2s+1 时默认 60 秒阶段只到 95（地面 106/107）→整阶段无威胁；
# 85 起 60 秒可到 116（约第 44 秒开始盖住地面）。旧存盘的 65 / -64 都迁到新默认；要回旧值改 #swon_lava_base 即可
execute if score #swon_lava_base swon_tmp matches -64 run scoreboard players set #swon_lava_base swon_tmp 85
execute if score #swon_lava_base swon_tmp matches 65 run scoreboard players set #swon_lava_base swon_tmp 85
execute if score #lava_y swon_tmp matches -64 run scoreboard players set #lava_y swon_tmp 85
execute if score #lava_y swon_tmp matches 65 run scoreboard players set #lava_y swon_tmp 85
execute unless score #flood_clock swon_tmp matches 0.. run scoreboard players set #flood_clock swon_tmp 0
execute unless score #lava_clock swon_tmp matches 0.. run scoreboard players set #lava_clock swon_tmp 0
execute unless score #state swon_state matches 0.. run scoreboard players set #state swon_state 0
execute unless score #phase swon_phase matches 0.. run scoreboard players set #phase swon_phase 0
execute unless score #timer swon_timer matches 0.. run scoreboard players set #timer swon_timer 0
# 重载时仅在对局中（1..5）保持接管；空闲或仅报名大厅（0/6）则幂等释放。
execute if score #state swon_state matches 1..5 run function swon:gamerule/acquire
execute unless score #state swon_state matches 1..5 run function swon:gamerule/release
execute if score #state swon_state matches 1..6 run function swon:ui/acquire_sidebar
execute unless score #state swon_state matches 1..6 run function swon:ui/release_sidebar
