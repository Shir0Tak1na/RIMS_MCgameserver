# 天弃之子报名参数：通用报名编号 4；人数上下限存 swon_cfg（默认 1..100，允许单人）
scoreboard players set #game rims_signup 4
execute unless score cfg_min swon_cfg matches 1..100 run scoreboard players set cfg_min swon_cfg 1
execute unless score cfg_max swon_cfg matches 1..100 run scoreboard players set cfg_max swon_cfg 100
execute if score cfg_max swon_cfg < cfg_min swon_cfg run scoreboard players operation cfg_max swon_cfg = cfg_min swon_cfg
scoreboard players operation #min rims_signup = cfg_min swon_cfg
scoreboard players operation #max rims_signup = cfg_max swon_cfg
