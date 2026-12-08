# spreadplayers 会把每个标记丢到随机 x/z 的地表上，不用知道地形高度
# 圆心固定用地图中心 (-120,-120)、半径 116：覆盖整张图（-239..0），又不会撒到图外的野地
# （之前按「圈心到地图边界的最短距离」算半径，圈心又在 -180..-60 中间三分之一，
#   半径只剩 55~60，物资就全挤在圈心附近了）
# 只打散地面点位；tag=loot_indoor 的点是建筑/树冠下的固定点，绝不能参与 spreadplayers（会被甩回地表）
spreadplayers -120 -120 6 116 false @e[type=armor_stand,tag=loot_point,tag=!loot_indoor]
# 先做垂直复核：每个点从地表往下找「有顶空腔」（树叶/屋顶下面），完成后由 scan_tick 调 place_all
schedule clear opencase:loot/ensure
schedule clear opencase:loot/settle
schedule clear opencase:loot/glow_end
schedule clear opencase:loot/scan_tick
function opencase:loot/scan_start
