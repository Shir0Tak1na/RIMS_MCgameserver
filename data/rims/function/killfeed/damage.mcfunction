# @s = 受害者：本次掉血 = 记录血量 - 当前血量
scoreboard players operation #d rims_kf = @s kf_hp
scoreboard players operation #d rims_kf -= #hp rims_kf
scoreboard players operation @s kf_last = #d rims_kf
execute if score @s kf_attacker matches 1.. run function rims:killfeed/credit
# 伤害提示：来源（伤害类型）+ 数值
scoreboard players set #ten rims_kf 10
scoreboard players operation #w rims_kf = #d rims_kf
scoreboard players operation #w rims_kf /= #ten rims_kf
scoreboard players operation #f rims_kf = #d rims_kf
scoreboard players operation #f rims_kf %= #ten rims_kf
execute store result storage rims:kf dmgw int 1 run scoreboard players get #w rims_kf
execute store result storage rims:kf dmgf int 1 run scoreboard players get #f rims_kf
function rims:killfeed/msg_hurt with storage rims:kf
