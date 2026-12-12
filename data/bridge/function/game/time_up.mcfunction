scoreboard players set timer br_time 0
execute if score 红队 br_score > 蓝队 br_score run function bridge:game/win_red
execute if score 蓝队 br_score > 红队 br_score run function bridge:game/win_blue
execute if score 红队 br_score = 蓝队 br_score run function bridge:game/overtime
