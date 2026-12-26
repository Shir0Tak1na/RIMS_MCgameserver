# 幂等启动服务：确保运行中的天坑侧栏归自己并挂上自续 tick（开局/加入/恢复共用）。
execute unless score #state pit_state matches 1 run return 0
function pit:ui/acquire
schedule clear pit:tick
schedule function pit:tick 1t
