# 仅由 rims:load 在 /reload 时调用：清理因 rims:plan/load 归零而孤立的报名状态(1)，并对齐 gamerule 所有权与 trace 配置。
execute if score #state duel_state matches 1 run scoreboard players set #state duel_state 0
execute if score #state duel_state matches 0 run function duel:arena/wipe_cancel
execute if score #state duel_state matches 0 run scoreboard players set #signup duel_tmp 0
execute if score #state duel_state matches 0 run function duel:gamerule/release
execute if score #state duel_state matches 0 run function duel:game/clear_identities
execute if score #state duel_state matches 0 run tag @a[tag=duel_pending] remove duel_pending
execute if score #state duel_state matches 0 in duel:arena run function duel:arena/release_chunks
# 若 reload 发生在单挑进行中，保持 gamerule 接管（不覆盖原快照）并恢复 duel 的 trace 适配配置
execute if score #state duel_state matches 2..3 run function duel:gamerule/acquire
execute if score #state duel_state matches 2..3 if score #kit duel_tmp matches 3 run data modify storage rims:gr req set value {rule:"natural_health_regeneration",owner:"duel",val:"false"}
execute if score #state duel_state matches 2..3 if score #kit duel_tmp matches 3 run function rims:gamerule/acquire with storage rims:gr req
execute if score #state duel_state matches 2..3 run function duel:trace_adapt/load
