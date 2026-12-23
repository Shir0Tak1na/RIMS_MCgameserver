# 备场钩子（天弃之子）
# 报名大厅：只在脏 / 未就绪 / 版本不符时重铺；game/finish 已经重建过就直接复用，不再重复等 20 秒
scoreboard players set #need_build swon_tmp 0
execute if score #map_dirty swon_map matches 1 run scoreboard players set #need_build swon_tmp 1
execute unless score #map_ready swon_map matches 1 run scoreboard players set #need_build swon_tmp 1
execute unless score #map_ver swon_map matches 3 run scoreboard players set #need_build swon_tmp 1
execute if score plan_mode rims_plan matches 1 if score #need_build swon_tmp matches 1 run function swon:arena/build
execute if score plan_mode rims_plan matches 1 if score #need_build swon_tmp matches 0 run function rims:plan/ready
# 立即发车：受理钩子已判定（现成场地会提前 ready），只有 plan_ready=0 时才铺
execute if score plan_mode rims_plan matches 2 if score plan_ready rims_plan matches 0 run function swon:arena/build
