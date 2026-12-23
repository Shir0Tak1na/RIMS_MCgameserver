# 报名：只收主世界等待区里、还不在对局中的人
# 报名只加标签 + 切冒险模式；真正的维度切换在 swon:start → swon:dim/enter
execute unless dimension minecraft:overworld run tellraw @s {"text":"[天弃之子] 请在主世界等待区报名（-361 92 -307）。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if score #state swon_state matches 1..4 run tellraw @s {"text":"[天弃之子] 对局进行中，等这一局结束再报名。","color":"red"}
execute if score #state swon_state matches 1..4 run return 0
tag @s add swon_participant
gamemode adventure @s
execute in minecraft:overworld run tp @s -361 92 -307 180 0
tellraw @s [{"text":"[天弃之子] 报名成功。","color":"green"},{"text":" 房主输入 /function swon:start 发车。","color":"gray"}]
