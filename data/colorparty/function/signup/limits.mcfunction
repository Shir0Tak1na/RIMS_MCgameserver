# 报名参数：色盲派对的上下限保存在 cp_cfg
scoreboard players set #game rims_signup 3
scoreboard players operation #min rims_signup = min_players cp_cfg
scoreboard players operation #max rims_signup = max_players cp_cfg
