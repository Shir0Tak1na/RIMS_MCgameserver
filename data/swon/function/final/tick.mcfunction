# DEATHMATCH 计时：60 秒压到 3×3 后锁定；胜负由 game/check_alive 判定
execute unless score #state swon_state matches 4 run return 0
scoreboard players remove #timer swon_timer 1
execute if score #timer swon_timer matches 600 run title @a actionbar {"text":"30 秒后缩到 3×3","color":"red"}
# 只在 1 → 0 的归零那 tick 触发一次；不能用 ..0，否则 0 以后每 tick 都重复标题/重设边界。
execute if score #timer swon_timer matches 0 run function swon:final/zone_lock
