# ============================================================
# 一键重建地图（分段清空 → 随机放置 → 填地下 → 挖 endfield 地下）
# 用法： /function pubb:mapgen/all
# 会清掉 65 层以上的一切方块，水面(64)与基岩(-64)保留
# 清空按 16x16 区块柱分 225 段（每 tick 1 根，只碰约 4 个区块），约 11 秒，峰值和一次 place template 相当
# 安全入口：重复执行会先作废上一轮整条链（令牌 + schedule 清理），不会叠图
# ============================================================
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players set mg_autostart mapgen 0
# 安全入口：开新局前先作废整条 mapgen 链，避免上一轮的 done / carve / 地下填充污染这一轮
schedule clear pubb:mapgen/clear_step
schedule clear pubb:mapgen/step
schedule clear pubb:mapgen/retry
schedule clear pubb:mapgen/carve
schedule clear pubb:mapgen/done
schedule clear pubb:mapgen/fill_under2
schedule clear pubb:mapgen/fill_under3
schedule clear pubb:mapgen/fill_under4
data remove storage pubb:mapgen job
data modify storage pubb:mapgen retry set value []
data remove storage pubb:mapgen failed
# 本轮建图令牌：done 只接受与它相同的完成回调，见 mapgen/done
scoreboard players add mg_gen mapgen 1
scoreboard players set #mg_expect mapgen 25
scoreboard players set mg_ok mapgen 0
scoreboard players set mg_retry_ok mapgen 0
scoreboard players set mg_failed mapgen 0
scoreboard players set #mg_done mapgen 0
scoreboard players set #map_failed rims_game 0
execute in pubb:arena run forceload add -120 -120 119 119
# 清空分段常量：15x15 根 16x16 区块柱
scoreboard players set #15 mapgen 15
scoreboard players set #16 mapgen 16
scoreboard players set #m239 mapgen -120
scoreboard players set mg_c mapgen 0
schedule function pubb:mapgen/clear_step 1t
