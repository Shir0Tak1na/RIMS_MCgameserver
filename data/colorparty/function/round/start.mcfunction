scoreboard players set state cp_state 3
scoreboard players operation #wait cp_tmp = round cp_round
scoreboard players remove #wait cp_tmp 1
scoreboard players operation #wait cp_tmp *= wait_step cp_cfg
scoreboard players operation timer cp_time = wait_start cp_cfg
scoreboard players operation timer cp_time -= #wait cp_tmp
execute if score timer cp_time < wait_min cp_cfg run scoreboard players operation timer cp_time = wait_min cp_cfg
scoreboard players operation #max cp_tmp = timer cp_time
scoreboard players set #gap cp_tmp 0
function colorparty:round/count_alive
function colorparty:round/pick_color
function colorparty:round/announce
function colorparty:ui/update
