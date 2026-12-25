# 中止钩子（PUBB）：计划被取消时按中止处理，别把半截状态留在 state 1/2
function pubb:game/stop
scoreboard players set #abort_silent rims_signup 0
