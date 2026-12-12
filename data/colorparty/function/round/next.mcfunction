scoreboard players set state cp_state 5
scoreboard players operation #gap cp_tmp = round_gap cp_cfg
scoreboard players add round cp_round 1
title @a subtitle {"text":"地板已恢复","color":"gray"}
title @a title {"text":"下一回合","color":"aqua","bold":true}
