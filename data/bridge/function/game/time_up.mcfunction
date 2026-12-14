# 加时开始后 timer 恒为 0，play_tick 会每 tick 调到这里：先拦掉
execute if score #overtime br_tmp matches 1 run return 0
scoreboard players set timer br_time 0
# 判胜统一走 game/win（原来这里另抄了一份同样的三分支）
function bridge:game/win
