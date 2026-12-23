# 收尾：先确认这是本轮建图的完成回调，再清残留掉落物，最后标记就绪
# 令牌不一致 = 上一轮残留的回调，直接丢掉，不碰状态机
execute unless score mg_gen_pending mapgen = mg_gen mapgen run return 0
# 建图没通过验收时绝不宣布就绪，也不自动开局
execute if score #map_failed rims_game matches 1 run return 0
execute in pubb:arena run kill @e[type=minecraft:item,x=-120,y=-64,z=-120,dx=240,dy=385,dz=240]
scoreboard players set #map_ready rims_game 1
# 备场完成：通知通用开场计划管理器（大厅倒计时 / 一键开局的入场都由它推进）
execute if score plan_game rims_plan matches 1 run function rims:plan/ready
# 兼容旧路径：手工把 mg_autostart 置 1 的调用仍可直接入场（新入口不再使用它）
execute if score mg_autostart mapgen matches 1 run scoreboard players set state rims_game 3
execute if score mg_autostart mapgen matches 1 run function pubb:zone/start
execute if score mg_autostart mapgen matches 1 run scoreboard players set mg_autostart mapgen 0
tellraw @a {"text":"[MapGen] 地图已就绪。","color":"green"}
