# 报名参数：战桥的上下限保存在 br_cfg
scoreboard players set #game rims_signup 2
scoreboard players operation #min rims_signup = min_players br_cfg
scoreboard players operation #max rims_signup = max_players br_cfg
