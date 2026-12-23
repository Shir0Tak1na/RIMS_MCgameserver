execute store result storage pubb:ext cleanup.id int 1 run scoreboard players get @s rx_trap_id
function pubb:trap/cleanup/owner with storage pubb:ext cleanup
tag @a remove rims_trap_selected
kill @s
