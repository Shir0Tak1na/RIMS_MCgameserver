# 仅由 rims:load 在 /reload 时调用：清理因 rims:plan/load 归零而孤立的报名状态(1)，并恢复世界规则/trace。
execute if score #state duel_state matches 1 run scoreboard players set #state duel_state 0
execute if score #state duel_state matches 0 run function duel:arena/wipe_cancel
execute if score #state duel_state matches 0 run scoreboard players set #signup duel_tmp 0
execute if score #state duel_state matches 0 run function duel:gamerule/release
execute if score #state duel_state matches 0 run function duel:game/clear_identities
execute if score #state duel_state matches 0 run tag @a[tag=duel_pending] remove duel_pending
execute if score #state duel_state matches 0 in duel:arena run function duel:arena/release_chunks
execute if score #state duel_state matches 0 if score #regen_saved duel_tmp matches 1 if score #old_regen duel_tmp matches 1 run gamerule natural_health_regeneration true
execute if score #state duel_state matches 0 if score #regen_saved duel_tmp matches 1 if score #old_regen duel_tmp matches 0 run gamerule natural_health_regeneration false
execute if score #state duel_state matches 0 run scoreboard players set #regen_saved duel_tmp 0
# 若 reload 发生在单挑进行中，恢复 duel 的 trace 适配配置
execute if score #state duel_state matches 2..3 run function duel:trace_adapt/load
