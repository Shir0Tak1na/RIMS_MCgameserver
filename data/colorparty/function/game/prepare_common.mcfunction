# 备场公共部分：只准备场地/区块，不选人、不清包、不传送
schedule clear colorparty:debug/build_now
scoreboard players set state cp_state 1
scoreboard players set #debug cp_tmp 0
scoreboard players set #build_wait cp_tmp 1
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 10000000
function colorparty:arena/forceload_on
