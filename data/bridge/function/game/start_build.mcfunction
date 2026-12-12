# 区块加载完成后的真正建场
scoreboard players set #build_wait br_tmp -1
execute unless score #ready br_tmp matches 1 run function bridge:arena/build
function bridge:arena/restore

team remove bridge_red
team remove bridge_blue
team add bridge_red
team add bridge_blue
team modify bridge_red color red
team modify bridge_red prefix {"text":"[红] ","color":"red"}
team modify bridge_red friendlyFire false
team modify bridge_red collisionRule pushOtherTeams
team modify bridge_blue color blue
team modify bridge_blue prefix {"text":"[蓝] ","color":"blue"}
team modify bridge_blue friendlyFire false
team modify bridge_blue collisionRule pushOtherTeams
team join bridge_red @a[tag=br_red]
team join bridge_blue @a[tag=br_blue]

execute as @a[tag=br_red] run function bridge:player/to_red
execute as @a[tag=br_blue] run function bridge:player/to_blue

scoreboard players set #lock br_tmp 0
scoreboard players set #overtime br_tmp 0
scoreboard players set #countdown br_tmp 60
scoreboard players set #reset br_tmp 0
scoreboard players set #over br_tmp 0
scoreboard players set #ui br_tmp 0
scoreboard players set timer br_time 0
scoreboard players set 红队 br_score 0
scoreboard players set 蓝队 br_score 0
scoreboard players operation 目标分 br_score = target_goals br_cfg
function bridge:ui/setup
gamerule keep_inventory true
gamerule pvp true
gamerule immediate_respawn true
scoreboard players set state br_state 2
title @a subtitle {"text":"3 秒后开始","color":"gray"}
title @a title {"text":"3","color":"gold","bold":true}
tellraw @a {"text":"[战桥] 对局即将开始，目标分 ","color":"gold","extra":[{"score":{"name":"target_goals","objective":"br_cfg"}},{"text":"。"}]}
