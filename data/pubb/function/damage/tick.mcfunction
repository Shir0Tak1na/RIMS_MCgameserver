# 每 tick 追踪存活玩家生命变化，产生实际伤害数字
execute in pubb:arena run execute if score state rims_game matches 3..7 as @a[tag=alive] run function pubb:damage/check
