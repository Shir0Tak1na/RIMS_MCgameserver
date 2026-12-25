# 建图完成：清掉落物 → 标记就绪 → 若有人在等发车则立刻发车
execute unless score mg_gen_pending swon_map = mg_gen swon_map run return 0
execute in swon:arena run kill @e[type=minecraft:item,distance=0..]
scoreboard players set #map_ready swon_map 1
scoreboard players set #map_ver swon_map 3
scoreboard players set #map_dirty swon_map 0
scoreboard players set #map_warn swon_tmp 0
# 有真场地图了，临时石台不用再铺（build_pad 看到这个标记会直接跳过）
scoreboard players set #pad swon_tmp 1
# 撒地面物资（PUBB 的 poor/medium/rich 战利品表），每局重建后自动刷新
function swon:arena/loot
tellraw @a {"text":"[天弃之子] 场地图已就绪。","color":"green"}
# 备场完成：通知通用开场计划管理器（报名大厅的倒计时等待 / 立即发车都由它推进）
execute if score plan_game rims_plan matches 4 run function rims:plan/ready
