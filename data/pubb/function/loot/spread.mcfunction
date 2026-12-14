# 撒点结束（summon_point 在数量归零时调用）
# 点位此时已经在自然地表上（水面/半砖/花草都算），这里不再 spreadplayers
# 先报一次数量：看到 0 就说明撒点链路断了（宏写错 / 区块没加载 / 圈心标记不在）
scoreboard players set #loot_pts rims_game 0
execute in pubb:arena run execute store result score #loot_pts rims_game run execute if entity @e[type=armor_stand,tag=loot_point,tag=!loot_indoor]
tellraw @a {"text":"[dbg] 撒点完成：地面点位 ","color":"dark_gray","extra":[{"score":{"name":"#loot_pts","objective":"rims_game"}},{"text":" 个","color":"dark_gray"}]}
# 垂直复核：按 cfg_roof 的比例往下找「有顶空腔」（屋顶/树叶下），完成后由 scan_tick 调 place_all
schedule clear pubb:loot/ensure
schedule clear pubb:loot/settle
schedule clear pubb:loot/glow_end
schedule clear pubb:loot/scan_tick
function pubb:loot/scan_start
