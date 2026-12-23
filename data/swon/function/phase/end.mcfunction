execute unless score #state swon_state matches 2 run return 0
function swon:disaster/phase/end
execute if score #phase swon_phase matches 1..9 run function swon:phase/next
execute if score #phase swon_phase matches 10 run function swon:final/wait_start
