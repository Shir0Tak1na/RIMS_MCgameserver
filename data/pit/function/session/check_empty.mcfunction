# 统一空场检查：主动 pit:leave 立即调用；最后一人断线时由 pit:tick 按 100 tick（5 秒）周期兜底调用。
# 先确认会话仍在运行，避免清理已结束的对局或误触计划取消。
execute unless score #state pit_state matches 1 run return 0
# 用距离参数把 @a 限定在 pit:arena 这一维度；无任何维度内在线 pit_player 时复用统一停止入口。
execute in pit:arena positioned 0 -60 0 unless entity @a[tag=pit_player,distance=0..100000000] run function pit:stop
