# /reload 或服务器重启会清掉 schedule 与待播队列；状态仍为运行时用它恢复 tick 与侧栏。
function pit:load
execute unless score #state pit_state matches 1 run tellraw @a {"text":"[天坑] 当前没有运行中的对局。","color":"gray"}
execute unless score #state pit_state matches 1 run return 0
# 会话榜与玩家标签、成绩一起保存在计分板中；这里只恢复计时器与侧栏，不清空离线参赛者的数据。
function pit:session/activate
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"已恢复运行中的天坑计时与侧栏。","color":"green"}]
