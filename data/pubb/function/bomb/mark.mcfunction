# 安全区小于 25x25 时不再标记/触发
scoreboard players operation #bomb_wd safe_zone = #z_s zone_state
execute if score #bomb_wd safe_zone matches ..24000 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24000 run return 0

# 在圈内随机选点：半径取实时边界直径的一半再乘 70%，但必须给 25×25 投放区留出半宽
scoreboard players set #two safe_zone 2
scoreboard players set #700 safe_zone 700
scoreboard players set #1000 safe_zone 1000
# 半径取标记时刻权威 current 的实时边长（×1000）：floor(S_milli * 700 / 2 / 1000 / 1000) = floor(0.35*S) 格
scoreboard players operation #bomb_r safe_zone = #z_s zone_state
scoreboard players operation #bomb_r safe_zone *= #700 safe_zone
scoreboard players operation #bomb_r safe_zone /= #two safe_zone
scoreboard players operation #bomb_r safe_zone /= #1000 safe_zone
scoreboard players operation #bomb_r safe_zone /= #1000 safe_zone
# 25×25 以目标格为中心、半宽 12 格：偏移上限再收紧为 floor(S/2)-12（不足则固定投在圈心）
scoreboard players operation #bomb_lim safe_zone = #z_s zone_state
scoreboard players operation #bomb_lim safe_zone /= #c2000 zone_calc
scoreboard players remove #bomb_lim safe_zone 12
execute if score #bomb_lim safe_zone matches ..0 run scoreboard players set #bomb_lim safe_zone 0
execute if score #bomb_r safe_zone > #bomb_lim safe_zone run scoreboard players operation #bomb_r safe_zone = #bomb_lim safe_zone
execute store result score #bdx safe_zone run random value -1000..1000
scoreboard players operation #bdx safe_zone *= #bomb_r safe_zone
scoreboard players operation #bdx safe_zone /= #1000 safe_zone
execute store result score #bdz safe_zone run random value -1000..1000
scoreboard players operation #bdz safe_zone *= #bomb_r safe_zone
scoreboard players operation #bdz safe_zone /= #1000 safe_zone
scoreboard players operation #bomb_x safe_zone = size_x safe_zone
scoreboard players operation #bomb_x safe_zone += #bdx safe_zone
scoreboard players operation #bomb_z safe_zone = size_z safe_zone
scoreboard players operation #bomb_z safe_zone += #bdz safe_zone
scoreboard players set #bomb_done safe_zone 1
scoreboard players set #bomb_state safe_zone 2
scoreboard players set #bomb_cd safe_zone 400
scoreboard players set #beam_cd safe_zone 0
execute store result storage pubb:bomb x int 1 run scoreboard players get #bomb_x safe_zone
execute store result storage pubb:bomb z int 1 run scoreboard players get #bomb_z safe_zone
function pubb:bomb/announce with storage pubb:bomb
execute as @a at @s run playsound minecraft:entity.ghast.warn master @s ~ ~ ~ 1 0.6
