# rims:plan abort 钩子（非宏）：清理报名态、标签与区块票据。
tag @a[tag=duel_pending] remove duel_pending
function duel:arena/wipe_cancel
scoreboard players set #signup duel_tmp 0
scoreboard players set #state duel_state 0
execute in duel:arena run function duel:arena/release_chunks
execute unless score #abort_silent duel_tmp matches 1 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"单挑报名已取消。","color":"red"}]
scoreboard players set #abort_silent duel_tmp 0
