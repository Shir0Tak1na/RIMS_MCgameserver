schedule clear colorparty:debug/build_now
execute if score #ready cp_tmp matches 1 run execute in colorparty:arena run fill -30 200 -30 29 200 29 minecraft:air
scoreboard players set #ready cp_tmp 0
function colorparty:arena/forceload_off

execute as @a[tag=cp_joined] run function colorparty:player/to_lobby
# 兜底：万一有人还留在场地维度里（迟到观众 / 刚复活的人）
function rims:dim/evacuate

tag @a remove cp_joined
tag @a remove cp_alive
tag @a remove cp_eliminated

function colorparty:gamerule/release
scoreboard players set state cp_state 0
scoreboard players set round cp_round 0
scoreboard players set timer cp_time 0
scoreboard players set #alive cp_tmp 0
scoreboard players set #target cp_tmp 0
scoreboard players set #fall cp_tmp 0
scoreboard players set #gap cp_tmp 0
scoreboard players set #over cp_tmp 0
scoreboard players set #ti cp_tmp 0
function colorparty:ui/cleanup
execute unless score #abort_silent rims_signup matches 1 run tellraw @a {"text":"[色盲派对] 已停止并返回准备区。","color":"yellow"}
