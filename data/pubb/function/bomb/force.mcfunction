# 立即排一次轰炸（跳过随机等待，1 秒后进入预告）：/function pubb:bomb/force
scoreboard players operation #bomb_wd safe_zone = #z_s zone_state
execute if score #bomb_wd safe_zone matches ..24000 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24000 run return 0
scoreboard players set #bomb_cd safe_zone 0
scoreboard players set #bomb_state safe_zone 1
title @a actionbar {"text":"[调试] 轰炸区将在 1 秒内进入预告","color":"yellow"}
