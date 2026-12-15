# 诊断：/function pubb:killfeed/test —— 手动走一遍伤害追溯链路（对局中途、生存模式下用）
tellraw @s {"text":"[kf test] 开始：伪造一次 3.50 点伤害事件","color":"gold"}
tellraw @s [{"text":"[kf] pid=","color":"gray"},{"score":{"name":"@s","objective":"rims_pid"}},{"text":" kf_attacker=","color":"gray"},{"score":{"name":"@s","objective":"kf_attacker"}},{"text":" trace_hp=","color":"gray"},{"score":{"name":"@s","objective":"trace_hp"}}]
title @s actionbar {"text":"actionbar object OK","color":"green"}
# 伪造 3.50 点掉血（350 百分位），再走一次正常结算：应看到飘字 3.5、受击提示与追溯面板
scoreboard players set @s trace_pend 250
scoreboard players set @s trace_pendab 100
function trace:hit
tellraw @s [{"text":"[kf] 结算后 承伤(×100)=","color":"gray"},{"score":{"name":"@s","objective":"trace_in"}},{"text":" 最近一击=","color":"gray"},{"score":{"name":"@s","objective":"trace_last"}}]
data get storage trace:data
function trace:probe
