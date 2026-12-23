# @s = 参赛玩家：有攒下的事件就先出一份追溯，再刷新快照（供下一次伤害算差值）
# 每个字段一个 objective（scoreboard 是「每个实体每个 objective 一个分数」）
execute if score @s trace_pend matches 1.. run function trace:hit
# 仅消耗伤害吸收层时 trace_pend 为 0、trace_pendab 为正：也要结算这一击
execute if score @s trace_pendab matches 1.. unless score @s trace_pend matches 1.. run function trace:hit
scoreboard players set @s trace_pend 0
# 上下文用完即清：这一击没有玩法写的原因时，下一击不会沿用上一击的
scoreboard players set @s trace_cause 0
scoreboard players set @s trace_kind 0
scoreboard players set @s trace_byp 0
scoreboard players set @s trace_pendab 0
execute store result score @s trace_hp run data get entity @s Health 100
execute store result score @s trace_ab run data get entity @s AbsorptionAmount 100
