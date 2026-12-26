# 仅用于“生存/冒险才参赛”的玩法（战桥、色盲派对）；调用方必须先设置 #game。
# 报名后切成创造/旁观的人自动退出本玩法候场，避免仍计入人数或被强行拉入。
execute as @a[tag=rims_signup_pending,gamemode=creative] if score @s rims_signup_game = #game rims_signup run tellraw @s {"text":"[RIMS] 你当前是创造模式，已退出本次报名候场；仅生存/冒险可参赛。","color":"yellow"}
execute as @a[tag=rims_signup_pending,gamemode=creative] if score @s rims_signup_game = #game rims_signup run function rims:signup/consume
execute as @a[tag=rims_signup_pending,gamemode=spectator] if score @s rims_signup_game = #game rims_signup run tellraw @s {"text":"[RIMS] 你当前是旁观模式，已退出本次报名候场；仅生存/冒险可参赛。","color":"yellow"}
execute as @a[tag=rims_signup_pending,gamemode=spectator] if score @s rims_signup_game = #game rims_signup run function rims:signup/consume
