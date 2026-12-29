# rims:plan abort 钩子（非宏）：清理 Duel 报名态、旧版残留标签与区块票据；统一报名候场名单保留（可预报名/复用）。
tag @a[tag=duel_pending] remove duel_pending
function duel:arena/wipe_cancel
scoreboard players set #signup duel_tmp 0
scoreboard players set #state duel_state 0
execute in duel:arena run function duel:arena/release_chunks
execute unless score #abort_silent rims_signup matches 1 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"单挑报名已取消，候场名单保留。","color":"red"}]
scoreboard players set #abort_silent rims_signup 0
