advancement revoke @s only pubb:killfeed/attack
# 只在 PUBB 竞技场内归因：全局成就对其他维度玩家也会触发，避免跨玩法误改 trace_att / kf_attacker
execute unless dimension pubb:arena run return 0
# 最近被伤害的玩家视为本次攻击的受害者；排除自己（否则会把自己记成攻击者，死亡时误判为自伤）
execute store result score #att rims_kf run scoreboard players get @s rims_pid
# 通用层认 trace_id：两份编号在正常情况下相等，但这里必须写通用层认的那个
scoreboard players set #tid trace_vals 0
execute store result score #tid trace_vals run scoreboard players get @s trace_id
execute at @s as @a[tag=kf_hurt,limit=1,sort=nearest,distance=0..] unless score @s rims_pid = #att rims_kf run scoreboard players operation @s kf_attacker = #att rims_kf
execute at @s as @a[tag=kf_hurt,limit=1,sort=nearest,distance=0..] unless score @s rims_pid = #att rims_kf run scoreboard players operation @s trace_att = #tid trace_vals
