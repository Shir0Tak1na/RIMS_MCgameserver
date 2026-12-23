# 驱动：找第一个主刑就停（#seer_hit=1），不主刑继续往下找
execute if score #seer_hit swon_tmp matches 1 run return 0
execute if score #seer_index swon_tmp >= #seer_count swon_tmp run return 0
execute store result storage swon:runtime seer.index int 1 run scoreboard players get #seer_index swon_tmp
function swon:disaster/effects/clause/seer/scan_entry with storage swon:runtime seer
scoreboard players add #seer_index swon_tmp 1
function swon:disaster/effects/clause/seer/scan
