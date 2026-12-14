# 重试一条 job：成功则走与首次放置完全相同的 after_place
$execute in pubb:arena run execute store success score mg_tmp mapgen run place template $(tpl) $(x) $(y) $(z) $(rot)
execute if score mg_tmp mapgen matches 1 run scoreboard players add mg_retry_ok mapgen 1
execute if score mg_tmp mapgen matches 1 run function pubb:mapgen/after_place
# 二次失败要计数留档：finish 据此拒绝收尾，diag 能直接看到失败的模板与坐标
execute if score mg_tmp mapgen matches 0 run scoreboard players add mg_failed mapgen 1
execute if score mg_tmp mapgen matches 0 run data modify storage pubb:mapgen failed append from storage pubb:mapgen job
