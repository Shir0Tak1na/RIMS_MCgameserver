# 每 tick 追踪存活玩家生命变化，产生实际伤害数字
execute if score state rims_game matches 3..7 as @a[tag=alive] run function rims:damage/check
