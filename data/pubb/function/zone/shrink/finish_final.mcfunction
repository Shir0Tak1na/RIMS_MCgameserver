# 死斗缩到 0×0 后只停圈；保留 current（中心、边长0）与 tier6，不再生成计划；基础伤害切到终局 2.0（200 按 0.01 点）
function pubb:zone/planner/clear
scoreboard players set #z_d0 zone_state 200
