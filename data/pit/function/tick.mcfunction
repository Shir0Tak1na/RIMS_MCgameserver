# 天坑自己的每 tick 链；不依赖 rims:tick，也不修改原版 tick 标签。state 不为 1 时自然停链。
execute unless score #state pit_state matches 1 run return 0
# 断线不会触发 pit:leave；由 session/tick 维护的 #scan_t 每 100 tick（5 秒）做一次空场兜底（主动退出已在 pit:leave 中立即检查）。
execute if score #scan_t pit_tmp matches 0 run function pit:session/check_empty
execute unless score #state pit_state matches 1 run return 0
schedule function pit:tick 1t
execute in pit:arena run function pit:session/tick
