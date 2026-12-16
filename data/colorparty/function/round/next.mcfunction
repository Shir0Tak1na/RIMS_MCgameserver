# 每回合重铺棋盘：原地覆盖（不清空，玩家脚下不断层）→ 生成（块大小随回合变小）→ 生成完由 gen_done 直接进 round/start
scoreboard players set state cp_state 1
scoreboard players set #build_wait cp_tmp -1
scoreboard players set #gen_mode cp_tmp 2
scoreboard players add round cp_round 1
title @a subtitle {"text":"正在重新铺设棋盘","color":"gray"}
title @a title {"text":"下一回合","color":"aqua","bold":true}
function colorparty:arena/regen
