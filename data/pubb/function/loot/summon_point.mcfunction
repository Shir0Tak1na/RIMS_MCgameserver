# 撒点主循环：每 tick 掷一个圆内随机点并落位；抽到圆外就下一 tick 重抽，不消耗数量
# 落位分两步：先在圈心召唤一个待落位标记（沿用旧写法），
#   再由 scatter_one 把它挪到随机列正上方、沉到地表，最后转正成 loot_point

# 1) 在 [-116,116] 上独立掷 dx / dz
execute store result score #lr rims_game run random value 0..232
scoreboard players remove #lr rims_game 116
execute store result score #lz rims_game run random value 0..232
scoreboard players remove #lz rims_game 116

# 2) 圆内判定：dx² + dz² <= r²（只在圆里撒，不撒到方角上）
scoreboard players operation #la rims_game = #lr rims_game
scoreboard players operation #la rims_game *= #lr rims_game
scoreboard players operation #lb rims_game = #lz rims_game
scoreboard players operation #lb rims_game *= #lz rims_game
scoreboard players operation #la rims_game += #lb rims_game

# 3) 圆外：不扣数量，下一 tick 重抽
execute if score #la rims_game > #r2 rims_game run schedule function pubb:loot/summon_point 1t
execute if score #la rims_game > #r2 rims_game run return 0

# 4) 圆内：召唤待落位标记 + 换算世界坐标，交给宏挪位置
scoreboard players remove loot_n safe_zone 1
scoreboard players operation #lx rims_game = #lr rims_game
scoreboard players operation #lx rims_game += #ax rims_game
scoreboard players operation #lz rims_game += #az rims_game
# 直接在地图中心上空召唤（scatter_one 下一步就会把它 tp 到随机列），不依赖圈心标记的存在与位置
execute in pubb:arena run summon armor_stand -1 320 -1 {Tags:["loot_new"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute store result storage pubb:loot_loot args.x int 1 run scoreboard players get #lx rims_game
execute store result storage pubb:loot_loot args.z int 1 run scoreboard players get #lz rims_game
function pubb:loot/scatter_one with storage pubb:loot_loot args

# 5) 还要就继续撒，撒完了进垂直复核
execute if score loot_n safe_zone matches 1.. run schedule function pubb:loot/summon_point 1t
execute if score loot_n safe_zone matches ..0 run function pubb:loot/spread
