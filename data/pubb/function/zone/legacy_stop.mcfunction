# 旧版本进行中对局检测：state 3..7 且本局新区域尚未初始化。只在 pubb:load 发现旧状态时调用。
execute unless score state rims_game matches 3..7 run return 0
execute if score #z_init zone_state matches 1 run return 0
# 旧版把大量临时值写在共享 safe_zone，并遗留 marker/bossbar；整局清空后走现有中止流程归位。
scoreboard players reset * safe_zone
execute in pubb:arena run kill @e[type=armor_stand,tag=zonez_centre]
function pubb:game/stop
