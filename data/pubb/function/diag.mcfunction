# 用法： /function pubb:diag
scoreboard players set #bw rims_game 0
execute if score #z_s zone_state matches 1.. run scoreboard players operation #bw rims_game = #z_s zone_state
execute if score #z_s zone_state matches 1.. run scoreboard players operation #bw rims_game /= #c1000 zone_calc
scoreboard players set #markers rims_game 0
scoreboard players operation #markers rims_game = #z_init zone_state

tellraw @s {"text":"──── R.I.M.S. 状态 ────","color":"#95ffe9","bold":true}
tellraw @s {"text":"毒圈当前边长：","color":"gray","extra":[{"score":{"name":"#bw","objective":"rims_game"}},{"text":"   区域初始化：","color":"gray"},{"score":{"name":"#markers","objective":"rims_game"}}]}
tellraw @s {"text":"状态机：","color":"gray","extra":[{"score":{"name":"state","objective":"rims_game"}},{"text":"（0空闲 1清场 2建图 3空投 4对局 5终局 6结算 7死斗）"}]}
tellraw @s {"text":"存活人数：","color":"gray","extra":[{"score":{"name":"alive","objective":"rims_game"}}]}
execute if score phasepre_time safe_zone matches -9999.. run tellraw @s {"text":"第0阶段剩余：","color":"gray","extra":[{"score":{"name":"phasepre_time","objective":"safe_zone"}}]}
tellraw @s {"text":"地图就绪标记：","color":"gray","extra":[{"score":{"name":"#map_ready","objective":"rims_game"}},{"text":"   开场等待剩余：","color":"gray"},{"score":{"name":"lobby_time","objective":"rims_game"}},{"text":"   额外等待：","color":"gray"},{"score":{"name":"#wait_extra","objective":"rims_game"}}]}
tellraw @s {"text":"建图进度：已清空 ","color":"gray","extra":[{"score":{"name":"mg_c","objective":"mapgen"}},{"text":" / 225 根区块柱   已放 ","color":"gray"},{"score":{"name":"mg_i","objective":"mapgen"}},{"text":" / 25"}]}
tellraw @s {"text":"模块验收：首次成功 ","color":"gray","extra":[{"score":{"name":"mg_ok","objective":"mapgen"}},{"text":"  重试成功 ","color":"gray"},{"score":{"name":"mg_retry_ok","objective":"mapgen"}},{"text":"  失败 ","color":"gray"},{"score":{"name":"mg_failed","objective":"mapgen"}},{"text":"  （合格线：成功合计 25、失败 0）","color":"gray"}]}
tellraw @s {"text":"建图失败标记：","color":"gray","extra":[{"score":{"name":"#map_failed","objective":"rims_game"}},{"text":"   本轮令牌：","color":"gray"},{"score":{"name":"mg_gen","objective":"mapgen"}},{"text":" / 待完成 ","color":"gray"},{"score":{"name":"mg_gen_pending","objective":"mapgen"}}]}
execute if data storage pubb:mapgen failed[0].tpl run tellraw @s {"text":"最近一条失败模板：","color":"red","extra":[{"nbt":"failed[0].tpl","storage":"pubb:mapgen","color":"red"},{"text":"  @ ","color":"red"},{"nbt":"failed[0].x","storage":"pubb:mapgen","color":"red"},{"text":", ","color":"red"},{"nbt":"failed[0].y","storage":"pubb:mapgen","color":"red"},{"text":", ","color":"red"},{"nbt":"failed[0].z","storage":"pubb:mapgen","color":"red"}]}
