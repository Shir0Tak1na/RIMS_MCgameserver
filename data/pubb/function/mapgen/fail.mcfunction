# 建图失败收尾：不宣布就绪、不自动开局，把失败信息留给管理员
# 由 mapgen/finish 在「成功模块数 != 25」或「有失败残留」时调用
scoreboard players set #map_failed rims_game 1
scoreboard players set #map_ready rims_game 0
scoreboard players set mg_autostart mapgen 0
schedule clear pubb:mapgen/done
# 失败后地图不会启用，把 225 个区块的强加载卸掉，别一直占着
execute in pubb:arena run forceload remove -120 -120 119 119
tellraw @a {"text":"[MapGen] 建图失败：有模块两次放置都没成功，本局不会自动开始。","color":"red","bold":true}
tellraw @a {"text":"[MapGen] 成功模块：","color":"red","extra":[{"score":{"name":"#mg_done","objective":"mapgen"}},{"text":" / 25   失败：","color":"red"},{"score":{"name":"mg_failed","objective":"mapgen"}}]}
tellraw @a {"text":"[MapGen] 用 /function pubb:diag 查看失败模块，修好后重新执行 /function pubb:game/run。","color":"red"}
