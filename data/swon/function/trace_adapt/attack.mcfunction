advancement revoke @s only swon:trace/attack
execute unless dimension swon:arena run return 0
scoreboard players operation #att trace_vals = @s trace_id
# 受害者 = 2 tick 内刚挨打、离攻击者最近的「场上活人」（旁观者/上一局残留编号不参与；distance=0.. 限制在同一维度）
execute at @s as @a[tag=swon_alive,tag=swon_hit_recv,limit=1,sort=nearest,distance=0..] unless score @s trace_id = #att trace_vals run scoreboard players operation @s trace_att = #att trace_vals
# 死亡归因要一份不被 trace:hit 吃掉的副本
execute at @s as @a[tag=swon_alive,tag=swon_hit_recv,limit=1,sort=nearest,distance=0..] unless score @s trace_id = #att trace_vals run scoreboard players operation @s swon_att = #att trace_vals
# 玩家对玩家的这一击记「玩家」；victim 里 flush 完会还原成当前灾害
data modify storage swon:trace cause set value "玩家"
execute at @s as @a[tag=swon_alive,distance=0..] if score @s trace_att = #att trace_vals run function swon:disaster/player_attack/victim
