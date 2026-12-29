# 每 tick 入口（由 rims:tick 在 duel:arena 维度调用）
# 报名候场只允许在主世界：离开主世界后视作放弃 Duel 候场。
function duel:signup/prune_non_overworld
# 0) 空闲态兜底：若断线选手/观战者稍后重连上线，立即安全送回主世界并清标签
execute if score #state duel_state matches 0..1 run function duel:game/clear_identities
# 对局中：只清历史/掉线重连的旧身份；已写入本局 #match 的当前选手与观战者不受影响。
execute if score #state duel_state matches 2..3 run function duel:game/clear_stale
# 1) 报名阶段：旧 duel_join trigger 保留为兼容入口（只负责打开统一模式选择菜单 / 退出统一报名）
execute if score #state duel_state matches 1 run scoreboard players enable @a duel_join
execute if score #state duel_state matches 1 as @a[scores={duel_join=1}] at @s run function duel:join
execute if score #state duel_state matches 1 as @a[scores={duel_join=2}] at @s run function duel:leave
execute if score #state duel_state matches 1 run scoreboard players set @a[scores={duel_join=1..}] duel_join 0
execute if score #state duel_state matches 1 run scoreboard players set @a[scores={duel_join=..-1}] duel_join 0
# 报名期间检查正常单挑位是否已满 2 人：无论来自自动报名、预报名还是手动报名，满员都把倒计时拨到 1，尽快发车
execute if score #state duel_state matches 1 if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 3 run function duel:signup/check_full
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
