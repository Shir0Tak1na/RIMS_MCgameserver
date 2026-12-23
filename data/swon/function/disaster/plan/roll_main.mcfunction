# #main_expire 是主刑实际覆盖的最后一个阶段；超过它才允许抽下一条
# 开局会清零，所以第一阶段必抽；cfg_x 中途调整也不会让两条正常主刑重叠
execute if score #phase swon_phase > #main_expire swon_tmp run function swon:disaster/plan/choose_main_persistent
