# 建图失败收尾：不宣布就绪、不自动开局，把失败信息留给管理员
# 由 mapgen/finish 在「成功模块数 != 25」或「有失败残留」时调用
scoreboard players set #map_failed rims_game 1
scoreboard players set #map_ready rims_game 0
scoreboard players set mg_autostart mapgen 0
schedule clear rims:mapgen/done
tellraw @a {"text":"[MapGen] 建图失败：有模块两次放置都没成功，本局不会自动开始。","color":"red","bold":true}
tellraw @a {"text":"[MapGen] 成功模块：","color":"red","extra":[{"score":{"name":"#mg_done","objective":"mapgen"}},{"text":" / 25   失败：","color":"red"},{"score":{"name":"mg_failed","objective":"mapgen"}}]}
tellraw @a {"text":"[MapGen] 用 /function rims:diag 查看失败模块，修好后重新执行 /function rims:game/run。","color":"red"}
