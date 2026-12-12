# 放置阶段结束：地基已由每个模块的 fill_module 填好，这里只挖 endfield 地下，最后 done
# 硬验收：25 格必须全部成功（首次成功 + 重试成功）且没有失败残留，否则不挖、不收尾
scoreboard players operation #mg_done mapgen = mg_ok mapgen
scoreboard players operation #mg_done mapgen += mg_retry_ok mapgen
execute if score mg_failed mapgen matches 0 if score #mg_done mapgen = #mg_expect mapgen run function rims:mapgen/carve
execute unless score mg_failed mapgen matches 0 run function rims:mapgen/fail
execute if score mg_failed mapgen matches 0 unless score #mg_done mapgen = #mg_expect mapgen run function rims:mapgen/fail
