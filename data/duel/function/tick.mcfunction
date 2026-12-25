# 每 tick 入口（由 rims:tick 在 duel:arena 维度调用）
# 0) 空闲态兜底：若断线选手/观战者稍后重连上线，立即安全送回主世界并清标签
execute if score #state duel_state matches 0 as @a[tag=duel_fighter] run function duel:game/release_fighter
execute if score #state duel_state matches 0 as @a[tag=duel_spec] run function duel:game/release_spec
# 1) 报名阶段：开启并消费 duel_join trigger（非 OP 可点击）
execute if score #state duel_state matches 1 run scoreboard players enable @a duel_join
execute if score #state duel_state matches 1 as @a[scores={duel_join=1}] at @s run function duel:lobby/join
execute if score #state duel_state matches 1 as @a[scores={duel_join=2}] at @s run function duel:lobby/leave
execute if score #state duel_state matches 1 run scoreboard players set @a[scores={duel_join=1..}] duel_join 0
execute if score #state duel_state matches 1 run scoreboard players set @a[scores={duel_join=..-1}] duel_join 0
# 2) 对局/倒计时阶段：开启并消费 duel_spec trigger（非参赛者可点击观战/退出观战）
execute if score #state duel_state matches 2..3 run scoreboard players enable @a[tag=!duel_fighter] duel_spec
execute if score #state duel_state matches 2..3 as @a[tag=!duel_fighter,scores={duel_spec=1}] at @s run function duel:lobby/spec_join
execute if score #state duel_state matches 2..3 as @a[tag=duel_spec,scores={duel_spec=2}] at @s run function duel:lobby/spec_leave
execute if score #state duel_state matches 2..3 run scoreboard players set @a[scores={duel_spec=1..}] duel_spec 0
execute if score #state duel_state matches 2..3 run scoreboard players set @a[scores={duel_spec=..-1}] duel_spec 0
# 3) 开战前 3 秒冻结倒计时
execute if score #state duel_state matches 2 run function duel:game/countdown_tick
# 4) 战斗进行中
execute if score #state duel_state matches 3 run function duel:game/fight_tick
