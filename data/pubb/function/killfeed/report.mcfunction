# @s = 死亡玩家：判定击杀者 / 自伤 / 环境死因，只广播一条
tag @a remove kf_killer
# 受害者自己的“最近击杀”标记先清掉，避免自判
tag @s remove kf_recent_killer
scoreboard players set #att rims_kf 0
execute if score @s kf_attacker matches 1.. run scoreboard players operation #att rims_kf = @s kf_attacker
execute if score @s kf_attacker matches 1.. unless score @s rims_pid = #att rims_kf as @a if score @s rims_pid = #att rims_kf run tag @s add kf_killer
# 远程击杀兜底：击杀者侧成就刚触发过，就把他当击杀者
execute in pubb:arena run execute unless entity @a[tag=kf_killer] if entity @a[tag=kf_recent_killer] as @a[tag=kf_recent_killer,limit=1] run tag @s add kf_killer
# 分支 1：有击杀者
execute in pubb:arena run execute if entity @a[tag=kf_killer] run function pubb:killfeed/report_kill
execute in pubb:arena run execute if entity @a[tag=kf_killer] run scoreboard players reset @s kf_attacker
execute in pubb:arena run execute if entity @a[tag=kf_killer] run return 0
# 分支 2：自伤（攻击者编号 = 自己）
scoreboard players set #kf_self rims_kf 0
execute if score @s kf_attacker matches 1.. run scoreboard players set #kf_self rims_kf 1
execute if score #kf_self rims_kf matches 1 run function pubb:killfeed/report_self
execute if score #kf_self rims_kf matches 1 run scoreboard players reset @s kf_attacker
execute if score #kf_self rims_kf matches 1 run return 0
# 分支 3：环境死亡
function pubb:killfeed/report_env
