# 每 tick（只对 br_alive 调）：数背包箭 → 按偏差阶梯补箭
# 冷却 = arrow_base - (arrow_max - 现有) × arrow_step（越缺补得越快），由 kit/arrow_cd 计算
execute store result score @s br_arrows run clear @s minecraft:arrow 0
# 超过目标就每 tick 收走 1 支，直到回到目标（不用宏也能适配任意 arrow_max）
execute if score @s br_arrows > arrow_max br_cfg run clear @s minecraft:arrow 1
execute if score @s br_arrows > arrow_max br_cfg run scoreboard players remove @s br_arrows 1
# 数量一变（射出去 / 补进来 / 捡到）就按新差值重设冷却：射空后不必等满那个「满额 15 秒」
execute unless score @s br_arrows = @s br_arrows_last run function bridge:kit/arrow_cd
scoreboard players operation @s br_arrows_last = @s br_arrows
scoreboard players remove @s br_arrow 1
execute if score @s br_arrow matches 1.. run return 0
# 冷却归零：先把冷却填上（背包满导致没补进去也不会每 tick 刷一支），再补 1 支
function bridge:kit/arrow_cd
execute if score @s br_arrows < arrow_max br_cfg run give @s minecraft:arrow 1
