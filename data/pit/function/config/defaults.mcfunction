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
# 地图接口：默认 1=经典天坑（maps/arena）；合法编号 1..999，未注册编号在建场时回退到 1。
execute unless score map pit_cfg matches 1..999 run scoreboard players set map pit_cfg 1
