# 安全区直径已经小于 25x25：取消尚未开始的轰炸，并标记本阶段不再补排
scoreboard players set #bomb_state safe_zone 0
scoreboard players set #bomb_done safe_zone 1
title @a actionbar {"text":"[轰炸区] 安全区已小于 25x25，停止后续投放","color":"gray"}
