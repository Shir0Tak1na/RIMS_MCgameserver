# 兜底：用同一个方块坐标检查，没有箱子就直接补一个
# 落点没算出来（bx/bz 还是哨兵值 9999）就不要补箱，避免在 (0,100,0) 附近凭空刷箱子
execute unless score bx drop_info matches -3000..3000 run return 0
execute unless score by drop_info matches -3000..3000 run return 0
execute unless score bz drop_info matches -3000..3000 run return 0
execute store result storage pubb:loot_ensure x int 1 run scoreboard players get bx drop_info
execute store result storage pubb:loot_ensure y int 1 run scoreboard players get by drop_info
execute store result storage pubb:loot_ensure z int 1 run scoreboard players get bz drop_info
function pubb:loot/ensure_check with storage pubb:loot_ensure
