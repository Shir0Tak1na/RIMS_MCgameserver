# 测试用：以你脚下为中心撒 30 个地面物资点（半径 110），走真实的撒点 + 垂直复核链路
# 用法： /function pubb:loot/test_zone
# ⚠ 会先删掉现有的 zonez_centre 标记和已刷出的地面物资点；对局进行中不要用

# 停掉可能在跑的撒点/复核链
schedule clear pubb:loot/summon_point
schedule clear pubb:loot/scan_tick
schedule clear pubb:loot/place_all
schedule clear pubb:loot/ensure
schedule clear pubb:loot/settle

# sink 的深度分要用 loot_scan
scoreboard objectives add loot_scan dummy "Loot Scan"

# 清掉上一批地面点（室内固定点保留）
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ #minecraft:shulker_boxes run setblock ~ ~ ~ air
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ minecraft:barrel run setblock ~ ~ ~ air
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_point,tag=!loot_indoor]
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_new]
execute in pubb:arena run kill @e[tag=lootglow]

# 锚点 = 脚下。先对齐到方块角再读 Pos：负数 Pos 直接转分是向零取整，会偏 1 格
execute in pubb:arena run kill @e[type=armor_stand,tag=zonez_centre,limit=10]
execute at @s align xyz run summon armor_stand ~ ~ ~ {Tags:["zonez_centre"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute in pubb:arena run execute store result score #ax rims_game run data get entity @e[type=armor_stand,tag=zonez_centre,limit=1] Pos[0]
execute in pubb:arena run execute store result score #az rims_game run data get entity @e[type=armor_stand,tag=zonez_centre,limit=1] Pos[2]
# 半径 110 → r² = 12100
scoreboard players set #r2 rims_game 12100
scoreboard players set #glow_on rims_game 0
team add loot_all
team modify loot_all color white
execute in pubb:arena run forceload add -120 -120 119 119
scoreboard players set loot_n safe_zone 30
tellraw @s {"text":"[Loot] 开始撒点（30 个点，半径 110，约 2 秒）...","color":"gold"}
function pubb:loot/summon_point
