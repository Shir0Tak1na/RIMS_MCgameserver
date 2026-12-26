# 报名参数：FBO 上下限保存在 fbo_cfg（默认 2~8 人），统一交给 rims:signup 校验。
scoreboard players set #game rims_signup 5
scoreboard players operation #min rims_signup = min_players fbo_cfg
scoreboard players operation #max rims_signup = max_players fbo_cfg
