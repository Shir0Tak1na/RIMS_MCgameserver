# 地图模板（ID 999 占位）：发车与 to_top 复活时调用；@s 是单个 fbo_alive 玩家，已在 fbo:arena。
# 必须覆盖 fbo_slot 1..8 的全部八个出生点（max_players 上限为 8）；坐标只是示例，请替换。
execute unless score #map fbo_tmp matches 999 run return 0
execute if score @s fbo_slot matches 1 run tp @s 3.5 64 3.5 135 0
execute if score @s fbo_slot matches 2 run tp @s 0.5 64 3.5 180 0
execute if score @s fbo_slot matches 3 run tp @s -3.5 64 3.5 -135 0
execute if score @s fbo_slot matches 4 run tp @s -3.5 64 0.5 -90 0
execute if score @s fbo_slot matches 5 run tp @s -3.5 64 -3.5 -45 0
execute if score @s fbo_slot matches 6 run tp @s 0.5 64 -3.5 0 0
execute if score @s fbo_slot matches 7 run tp @s 3.5 64 -3.5 45 0
execute if score @s fbo_slot matches 8 run tp @s 3.5 64 0.5 90 0
