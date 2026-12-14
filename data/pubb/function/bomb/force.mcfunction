# 立即排一次轰炸（跳过随机等待，1 秒后进入预告）：/function pubb:bomb/force
execute in pubb:arena run execute store result score #bomb_wd safe_zone run worldborder get
execute if score #bomb_wd safe_zone matches ..24 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24 run return 0
scoreboard players set #bomb_cd safe_zone 0
scoreboard players set #bomb_state safe_zone 1
title @a actionbar {"text":"[调试] 轰炸区将在 1 秒内进入预告","color":"yellow"}
