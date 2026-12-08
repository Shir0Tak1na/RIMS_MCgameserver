# 强制结束空投（reset / 重开时用）
scoreboard players set drop_active rims_drop 0
scoreboard players set drop_grace rims_drop 0
schedule clear rims:drop/launch
scoreboard players set drop_wait rims_drop -1
# 注意：这里不摘鞘翅——人在空中被摘下装备会直接摔死。
# 鞘翅会在下一局 begin 的 clear @a 里被一起清掉。
tag @a remove skydiving
