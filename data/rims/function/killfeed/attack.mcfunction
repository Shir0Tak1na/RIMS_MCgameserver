advancement revoke @s only rims:killfeed/attack
# 最近被伤害的玩家视为本次攻击的受害者；排除自己（否则会把自己记成攻击者，死亡时误判为自伤）
execute store result score #att rims_kf run scoreboard players get @s rims_pid
execute at @s as @a[tag=kf_hurt,limit=1,sort=nearest] unless score @s rims_pid = #att rims_kf run scoreboard players operation @s kf_attacker = #att rims_kf
