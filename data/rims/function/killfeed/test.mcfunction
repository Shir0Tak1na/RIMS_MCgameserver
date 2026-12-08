# 诊断：/function rims:killfeed/test
tellraw @s {"text":"[kf test] 开始（请在生存模式下）","color":"gold"}
tellraw @s [{"text":"[kf] kf_hp=","color":"gray"},{"score":{"name":"@s","objective":"kf_hp"}},{"text":" #hp="},{"score":{"name":"#hp","objective":"rims_kf"}},{"text":" pid="},{"score":{"name":"@s","objective":"rims_pid"}}]
data get storage rims:kf
scoreboard players get @s kf_hp
scoreboard players get @s rims_pid
title @s actionbar {"text":"actionbar object OK","color":"green"}
tellraw @s [{"text":"tellraw array OK","color":"aqua"}]
data modify storage rims:kf cause set value "诊断"
data modify storage rims:kf dmgw set value 9
data modify storage rims:kf dmgf set value 9
function rims:killfeed/msg_hurt with storage rims:kf
# 强制触发一次掉血检测：把 kf_hp 拉高再跑 hp
scoreboard players set @s kf_hp 9999
function rims:killfeed/hp
tellraw @s [{"text":"[kf] 强制检测后 kf_hp=","color":"gray"},{"score":{"name":"@s","objective":"kf_hp"}}]
