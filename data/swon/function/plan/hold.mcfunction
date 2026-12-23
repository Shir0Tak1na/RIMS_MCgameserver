# 等场地钩子（天弃之子）：报名倒计时已归零，但场地图还在生成
# 停 0 秒、提示一次，建好后由计划管理器自动发车；没人报名则取消
scoreboard players operation #lobby_timer swon_tmp = plan_timer rims_plan
function swon:ui/lobby_bar
scoreboard players set #lobby_n swon_tmp 0
execute as @a[tag=swon_participant] at @s if dimension minecraft:overworld run scoreboard players add #lobby_n swon_tmp 1
execute if score plan_hold rims_plan matches 1 if score #lobby_n swon_tmp matches 1.. run tellraw @a {"text":"[天弃之子] 场地图还在生成，倒计时暂停，建好后自动发车。","color":"yellow"}
execute if score plan_hold rims_plan matches 1 if score #lobby_n swon_tmp matches 1.. run title @a actionbar [{"text":"正在生成场地图 · 已报名 ","color":"yellow"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"yellow"}]
execute if score plan_mode rims_plan matches 1 if score #lobby_n swon_tmp matches ..0 run scoreboard players set plan_reject rims_plan 1
