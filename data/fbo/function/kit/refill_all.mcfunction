# 补装周期到：先重置计时，再逐个检查当前存活玩家。
scoreboard players set #kit_timer fbo_tmp 0
execute as @a[tag=fbo_alive] run function fbo:kit/refill_one
