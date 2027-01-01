# 每 tick 兜底清理不属于当前会话的在线残留：空闲时任何 pit_player 都视为上一场未退出的身份；
# 运行中 pit_sid 不等于当前 #sid 的玩家也属于旧会话（断线时 stop 无法执行 as @a 清到他们）。
# 只清在线玩家；真正断线者待重连进入 rims:tick 后再清。
execute unless score #state pit_state matches 1 as @a[tag=pit_player] run function pit:player/exit
execute if score #state pit_state matches 1 as @a[tag=pit_player] unless score @s pit_sid = #sid pit_tmp run function pit:player/exit
