# 报名参数：PUBB 的上下限保存在 rims_cfg
scoreboard players set #game rims_signup 1
scoreboard players operation #min rims_signup = min_players rims_cfg
scoreboard players operation #max rims_signup = max_players rims_cfg
