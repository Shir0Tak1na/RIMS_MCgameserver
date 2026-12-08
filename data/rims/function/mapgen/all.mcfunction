# ============================================================
# 一键重建地图（分段清空 → 随机放置 → 填地下 → 挖 endfield 地下）
# 用法： /function rims:mapgen/all
# 会清掉 65 层以上的一切方块，基岩(64)保留
# 清空按 16x16 区块柱分 225 段（每 tick 1 根，只碰约 4 个区块），约 11 秒，峰值和一次 place template 相当
# 注意：中途不要重复执行，否则会叠
# ============================================================
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players set mg_autostart mapgen 0
forceload add -239 -239 0 0
# 清空分段常量：15x15 根 16x16 区块柱
scoreboard players set #15 mapgen 15
scoreboard players set #16 mapgen 16
scoreboard players set #m239 mapgen -239
scoreboard players set mg_c mapgen 0
schedule clear rims:mapgen/clear_step
schedule function rims:mapgen/clear_step 1t
