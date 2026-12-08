# 地面物资刷新：以安全区中心为圆心随机撒点，再按权重放箱子
# 想要更多/更少物资，改下面的 100 即可（每 tick 生成一个点，100 个约 5 秒）
# 先把上一局的点位和箱子/潜影盒清掉（静默版，不刷屏）
# 只清「地面随机点」：室内固定点（loot_indoor）是建图时埋好的，必须留着
# 停掉上一轮可能还在跑的垂直复核，避免它中途把 place_all 提前叫出来
schedule clear opencase:loot/scan_tick
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ #minecraft:shulker_boxes run setblock ~ ~ ~ air
execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] at @s if block ~ ~ ~ minecraft:barrel run setblock ~ ~ ~ air
kill @e[type=armor_stand,tag=loot_point,tag=!loot_indoor]
kill @e[tag=lootglow]
forceload add -239 -239 0 0

# 统一光色：不再按品质分色，避免跳伞时一眼看出哪个是 rich
team add loot_all
team modify loot_all color white

scoreboard players set #glow_on rims_game 0
# 地面随机点数量 = cfg_loot（室内固定物资点单独计算，不占用这个总数）
scoreboard players operation loot_n safe_zone = cfg_loot rims_cfg
function opencase:loot/summon_point
