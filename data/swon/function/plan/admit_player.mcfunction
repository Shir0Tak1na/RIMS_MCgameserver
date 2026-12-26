# 入场时把一名通用报名者（game=4）转成天弃之子参赛者并摘掉报名标记
# 若报名者刚结束/正在进行天坑对局：先按正常离场规则退出天坑、回主世界等待区，随后 swon:dim/enter 送进场地上空
execute if entity @s[tag=pit_player] run function rims:transfer/leave_pit
tag @s add swon_participant
function rims:signup/consume
