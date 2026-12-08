# 收尾：标记就绪、按 autostart 决定是否直接开局、清残留
scoreboard players set #map_ready rims_game 1
execute if score mg_autostart mapgen matches 1 run scoreboard players set state rims_game 3
execute if score mg_autostart mapgen matches 1 run function zonez:zstart
execute if score mg_autostart mapgen matches 1 run scoreboard players set mg_autostart mapgen 0
kill @e[type=item,x=-239,y=60,z=-239,dx=240,dy=260,dz=240]
tellraw @a {"text":"[MapGen] 地图已就绪。","color":"green"}
