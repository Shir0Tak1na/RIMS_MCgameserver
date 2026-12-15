# @s = 挨打的人：在伤害生效的瞬间记下这一下掉了多少
# 玩法在自己的 entity_hurt_player 成就奖励函数里调它 —— 致死那一击也能拿到准确数值
# （每 tick 对比血量的做法会被 doImmediateRespawn 骗过去：玩家当场复活回满血，最后一击看不见）
execute unless entity @s[tag=trace_on] run return 0
# 受伤窗口：玩法随后写的 trace_att 只对这一下（含同一 tick 的下一段）有效
scoreboard players set @s trace_win 2
execute store result score #now_hp trace_vals run data get entity @s Health 100
execute store result score #now_ab trace_vals run data get entity @s AbsorptionAmount 100
# 生命：治疗 / 重生回满是负值，不算伤害
scoreboard players operation #dd trace_vals = @s trace_hp
scoreboard players operation #dd trace_vals -= #now_hp trace_vals
execute if score #dd trace_vals matches ..-1 run scoreboard players set #dd trace_vals 0
scoreboard players operation @s trace_pend += #dd trace_vals
# 吸收层：金苹果 / 异色紫水晶那部分单独记一笔
scoreboard players operation #dd trace_vals = @s trace_ab
scoreboard players operation #dd trace_vals -= #now_ab trace_vals
execute if score #dd trace_vals matches ..-1 run scoreboard players set #dd trace_vals 0
scoreboard players operation @s trace_pendab += #dd trace_vals
# 同一 tick 里的第二段伤害要从新血量起算
scoreboard players operation @s trace_hp = #now_hp trace_vals
scoreboard players operation @s trace_ab = #now_ab trace_vals
