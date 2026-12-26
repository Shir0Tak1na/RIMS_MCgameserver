# 取消 / 中止：先让玩法收拾自己的场面，再释放槽位
function rims:music/stop
function rims:lobby/stop
function rims:plan/hook/abort
scoreboard players operation plan_last_game rims_plan = plan_game rims_plan
scoreboard players set plan_last_result rims_plan 2
function rims:plan/free
