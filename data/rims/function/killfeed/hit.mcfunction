# @s = 攻击者：显示本次造成的伤害
scoreboard players set #ten rims_kf 10
scoreboard players operation #hw rims_kf = #d rims_kf
scoreboard players operation #hw rims_kf /= #ten rims_kf
scoreboard players operation #hf rims_kf = #d rims_kf
scoreboard players operation #hf rims_kf %= #ten rims_kf
execute store result storage rims:kf dmgw int 1 run scoreboard players get #hw rims_kf
execute store result storage rims:kf dmgf int 1 run scoreboard players get #hf rims_kf
function rims:killfeed/msg_hit with storage rims:kf
execute at @s run playsound minecraft:block.note_block.pling player @s ~ ~ ~ 0.35 1.8
