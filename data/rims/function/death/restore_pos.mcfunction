# 把玩家传送回上一 tick 记录的存活坐标，让尸体箱与尸体生成在真实死亡点
execute if score @s rims_px matches -30000000..30000000 run function rims:death/restore_pos_write
