# 撤掉 tick 每 tick 续上的 2 秒饥饿，避免事件结束后仍残留
effect clear @a[tag=swon_participant,distance=0..] minecraft:hunger
