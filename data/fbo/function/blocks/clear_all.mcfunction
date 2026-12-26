# 只在 fbo:arena 调用：对局结束、中止或发车中止时清掉全部临时羊毛与追踪标记。
# 1) 优先按追踪标记精确清除所有已知羊毛；
execute as @e[type=minecraft:marker,tag=fbo_wool_tracked] at @s run function fbo:blocks/expire
# 2) 仅当本局确实放置过羊毛时，按记录的 Y 边界（±6..+8 格）兜底扫描漏标羊毛；未放羊毛时 0 条 fill。
execute if score #wool_has_bounds fbo_tmp matches 1 run scoreboard players operation #cb_y fbo_tmp = #wool_min_y fbo_tmp
execute if score #wool_has_bounds fbo_tmp matches 1 run function fbo:blocks/clear_band_step
# 3) 重置本局边界与残留标记
scoreboard players set #wool_has_bounds fbo_tmp 0
kill @e[type=minecraft:marker,tag=fbo_wool_tracked]
