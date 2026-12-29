# @s = 存活参赛者。zone_join 作为本局编号：离线旧号残留首次在线时重新绑定并清暴露。
execute unless score @s zone_join = #z_match zone_state run scoreboard players set @s zone_exposure 0
execute unless score @s zone_join = #z_match zone_state run scoreboard players operation @s zone_join = #z_match zone_state
# 只用玩家位置中心点的 X/Z（×1000），且不含高度
execute store result score #z_px zone_calc run data get entity @s Pos[0] 1000
execute store result score #z_pz zone_calc run data get entity @s Pos[2] 1000
scoreboard players add @s zone_exposure 1
# 边界包含：位于四条边及其内部都算安全，立即清零
execute if score #z_px zone_calc >= #z_xmin zone_state if score #z_px zone_calc <= #z_xmax zone_state if score #z_pz zone_calc >= #z_zmin zone_state if score #z_pz zone_calc <= #z_zmax zone_state run scoreboard players set @s zone_exposure 0
execute if score @s zone_exposure matches ..0 run return 0
# 个人计时：连续暴露 t=20,40,60… 时各结算一次
scoreboard players operation #z_mod zone_calc = @s zone_exposure
scoreboard players operation #z_mod zone_calc %= #c20 zone_calc
execute unless score #z_mod zone_calc matches 0 run return 0
function pubb:zone/damage/calculate
