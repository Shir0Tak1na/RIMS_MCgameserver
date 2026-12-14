# 正式入场：只在「建图完成、等待中」时执行一次
execute unless score state rims_game matches 2 run return 0
bossbar set phase_barwait visible false
schedule clear pubb:game/lobby_tick
scoreboard players set #wait_extra rims_game 0
# 先置 3 再启动：这样 zstart 里的分支（地面撒点模式会置 4）不会被覆盖
scoreboard players set state rims_game 3
function pubb:zone/start
tellraw @a {"text":"[dbg] lobby_go → zstart 已调用","color":"dark_gray"}
