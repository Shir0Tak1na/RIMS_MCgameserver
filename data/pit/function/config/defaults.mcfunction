# 只补缺失或非法的配置，已有值不覆盖。管理员用 scoreboard players set <键> pit_cfg <值> 调整。
execute unless score max_level pit_cfg matches 1..100 run scoreboard players set max_level pit_cfg 10
execute unless score xp_per_level pit_cfg matches 1..10000 run scoreboard players set xp_per_level pit_cfg 100
execute unless score level_reward pit_cfg matches 1..10000 run scoreboard players set level_reward pit_cfg 50
execute unless score kill_gold pit_cfg matches 1..10000 run scoreboard players set kill_gold pit_cfg 15
execute unless score kill_xp pit_cfg matches 1..10000 run scoreboard players set kill_xp pit_cfg 10
execute unless score prestige_max pit_cfg matches 1..100 run scoreboard players set prestige_max pit_cfg 10
execute unless score price_gapple pit_cfg matches 1..100000 run scoreboard players set price_gapple pit_cfg 60
execute unless score price_pearl pit_cfg matches 1..100000 run scoreboard players set price_pearl pit_cfg 30
execute unless score price_steak pit_cfg matches 1..100000 run scoreboard players set price_steak pit_cfg 12
execute unless score price_arrows pit_cfg matches 1..100000 run scoreboard players set price_arrows pit_cfg 10
# 报名配置：启动报名后的时长（秒）；普通报名人数范围（默认允许单人，保留原单人生存玩法）
execute unless score signup_time pit_cfg matches 1..3600 run scoreboard players set signup_time pit_cfg 60
execute unless score min_players pit_cfg matches 1..100 run scoreboard players set min_players pit_cfg 1
execute unless score max_players pit_cfg matches 1..100 run scoreboard players set max_players pit_cfg 100
