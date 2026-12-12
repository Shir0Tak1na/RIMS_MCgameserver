scoreboard players set state cp_state 2
scoreboard players set #countdown cp_tmp 60
scoreboard players set round cp_round 0
function colorparty:ui/setup
title @a subtitle {"text":"准备入场","color":"gray"}
title @a title {"text":"3","color":"aqua","bold":true}
