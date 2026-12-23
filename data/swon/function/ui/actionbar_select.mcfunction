# 从上次位置向后找下一条持续灾害；最多扫描一轮，全部是直接伤害时不发送空提示
execute if score #ab_scan swon_tmp >= #ab_n swon_tmp run return 0
scoreboard players add #ab_index swon_tmp 1
execute if score #ab_index swon_tmp >= #ab_n swon_tmp run scoreboard players set #ab_index swon_tmp 0
execute store result storage swon:ui loop.index int 1 run scoreboard players get #ab_index swon_tmp
scoreboard players add #ab_scan swon_tmp 1
function swon:ui/actionbar_candidate with storage swon:ui loop
execute if score #ab_found swon_tmp matches 0 run function swon:ui/actionbar_select
