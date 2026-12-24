# 地图接口：发车前把配置 map（fbo_cfg）解析为已注册地图编号（#map fbo_tmp）。
# 只能由 game/start 调用。先重置 #map_ok 与默认淘汰线，再让每个已注册地图的 meta 自我登记。
# 当前只启用 MapGen；编号越界或 meta 未登记（未注册/守卫写错/漏设 #map_ok）时，回退到地图 1（mapgen）。
scoreboard players add map fbo_cfg 0
execute unless score map fbo_cfg matches 1..999 run tellraw @a [{"text":"[FBO] 地图编号无效（当前只启用 1=mapgen），已改为地图 1。","color":"red"}]
execute unless score map fbo_cfg matches 1..999 run scoreboard players set map fbo_cfg 1
scoreboard players operation #map fbo_tmp = map fbo_cfg
scoreboard players set #map_ok fbo_tmp 0
# meta 可以覆盖它；默认值是防呆，避免缺字段时出现无淘汰线的对局。
scoreboard players set #fall_y fbo_tmp 56
function #fbo:map/meta
execute if score #map_ok fbo_tmp matches 0 run tellraw @a [{"text":"[FBO] 地图编号 ","color":"red"},{"score":{"name":"#map","objective":"fbo_tmp"},"color":"yellow"},{"text":" 未注册或未启用，已回退到地图 1（mapgen）。","color":"red"}]
execute if score #map_ok fbo_tmp matches 0 run scoreboard players set map fbo_cfg 1
execute if score #map_ok fbo_tmp matches 0 run scoreboard players set #map fbo_tmp 1
# 本次调用的 #map_ok 仍是 0，所以会额外触发地图 1 的 meta；若地图 1 也缺失则不会崩溃。
execute if score #map_ok fbo_tmp matches 0 run function #fbo:map/meta
