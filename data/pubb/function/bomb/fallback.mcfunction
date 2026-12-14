# 兜底：本阶段 90 秒内一次轰炸都没排上 → 立刻补排一次（1~10 秒后进入预告）
# 先关掉兜底计时，避免安全区不足时每 tick 重复触发
scoreboard players set #bomb_fb safe_zone -1
execute in pubb:arena run execute store result score #bomb_wd safe_zone run worldborder get
execute if score #bomb_wd safe_zone matches ..24 run function pubb:bomb/cancel
execute if score #bomb_wd safe_zone matches ..24 run return 0
execute unless score #match_live rims_game matches 1 run return 0
execute if score #bomb_done safe_zone matches 1 run return 0
execute if score #bomb_state safe_zone matches 1..3 run return 0
scoreboard players set #bomb_state safe_zone 1
execute store result score #bomb_cd safe_zone run random value 20..200
