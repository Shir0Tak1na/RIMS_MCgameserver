# 报名播报里的 [退出报名] 按钮：按玩家自己的候场所属玩法退出
execute unless entity @s[type=minecraft:player] run return 0
execute unless entity @s[tag=rims_signup_pending] run tellraw @s {"text":"[RIMS] 你不在报名候场名单里。","color":"gray"}
execute unless entity @s[tag=rims_signup_pending] run return 0
scoreboard players operation #game rims_signup = @s rims_signup_game
function rims:signup/leave_game
