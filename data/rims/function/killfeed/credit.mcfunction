# 把这次伤害记到攻击者头上（按 pid 查找），并给攻击者命中提示
scoreboard players operation #att rims_kf = @s kf_attacker
execute as @a if score @s rims_pid = #att rims_kf run scoreboard players operation @s kf_dmg += #d rims_kf
execute as @a if score @s rims_pid = #att rims_kf run function rims:killfeed/hit
