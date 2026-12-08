# 空投默认配置。只在第一次（drop_cfg 还没被设成 1）时写入，
# 之后 /reload 不会覆盖你自己调过的参数。
#   drop_enabled  1 = 开局走空投进场，0 = 直接地面撒点
#   drop_high     空投高度（y）
scoreboard players set drop_enabled rims_drop 1
scoreboard players set drop_high rims_drop 300
scoreboard players set drop_active rims_drop 0
scoreboard players set drop_wait rims_drop -1
scoreboard players set drop_cfg rims_drop 1
