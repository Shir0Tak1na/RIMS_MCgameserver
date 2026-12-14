# 轰炸区状态机（每 tick）：1=随机等待 2=20 秒预告+光柱 3=15 秒轰炸 0=空闲
# 兜底倒计时：本阶段 90 秒内没排过轰炸就补排一次
execute if score #bomb_fb safe_zone matches 1.. run scoreboard players remove #bomb_fb safe_zone 1
execute if score #bomb_fb safe_zone matches 0 run function pubb:bomb/fallback
# 等待/预告/轰炸阶段如果安全区已经小于 25x25，取消尚未开始或正在进行的轰炸
execute in pubb:arena run execute if score #bomb_state safe_zone matches 1..3 store result score #bomb_wd safe_zone run worldborder get
execute if score #bomb_state safe_zone matches 1..3 if score #bomb_wd safe_zone matches ..24 run function pubb:bomb/cancel
# 等待阶段
execute if score #bomb_state safe_zone matches 1 run scoreboard players remove #bomb_cd safe_zone 1
execute if score #bomb_state safe_zone matches 1 if score #bomb_cd safe_zone matches ..0 run function pubb:bomb/mark
# 预告阶段：光柱 + 倒计时提示
execute if score #bomb_state safe_zone matches 2 run scoreboard players remove #bomb_cd safe_zone 1
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches 60 run title @a actionbar {"text":"[轰炸区] 3 秒后开始","color":"red","bold":true}
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches 20 run title @a actionbar {"text":"[轰炸区] 1 秒后开始","color":"dark_red","bold":true}
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..0 run function pubb:bomb/begin
# 光柱（每 4 tick 补一次粒子）
execute if score #bomb_state safe_zone matches 2..3 run scoreboard players remove #beam_cd safe_zone 1
execute if score #bomb_state safe_zone matches 2..3 if score #beam_cd safe_zone matches ..0 run function pubb:bomb/beam
execute if score #bomb_state safe_zone matches 2..3 if score #beam_cd safe_zone matches ..0 run scoreboard players set #beam_cd safe_zone 4
# 轰炸阶段：每 0.375 秒一发（7/8 tick 交替），15 秒结束
execute if score #bomb_state safe_zone matches 3 run scoreboard players remove #bomb_cd safe_zone 1
execute if score #bomb_state safe_zone matches 3 run scoreboard players remove #bomb_dcd safe_zone 1
execute if score #bomb_state safe_zone matches 3 if score #bomb_dcd safe_zone matches ..0 run function pubb:bomb/drop
execute if score #bomb_state safe_zone matches 3 if score #bomb_cd safe_zone matches ..0 run function pubb:bomb/end
# 轰炸 TNT / 火球的橙色光晕/拖尾
execute as @e[type=minecraft:fireball,tag=rims_bomb] at @s run particle minecraft:dust{color:[1.0,0.45,0.0],scale:1.5} ~ ~0.3 ~ 0.25 0.25 0.25 0.0 3 force
execute as @e[type=minecraft:tnt,tag=rims_bomb] at @s run particle minecraft:dust{color:[1.0,0.45,0.0],scale:1.5} ~ ~0.3 ~ 0.25 0.25 0.25 0.0 3 force
