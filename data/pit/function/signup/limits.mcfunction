# 报名参数：天坑的上下限保存在 pit_cfg（默认允许单人，保留原有单人生存玩法）
scoreboard players set #game rims_signup 6
scoreboard players operation #min rims_signup = min_players pit_cfg
scoreboard players operation #max rims_signup = max_players pit_cfg
