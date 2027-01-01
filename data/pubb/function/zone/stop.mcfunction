# 比赛结束：停止计时/缩小/伤害/显示，清理本局所有玩家的暴露附属数据（区域权威值保留供结算画面查看）
scoreboard players set #z_run zone_state 0
scoreboard players set #z_shrinking zone_state 0
scoreboard players set #z_has_plan zone_state 0
function pubb:zone/damage/clear_all
