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
# 队友之间不互推（可穿身而过），敌人照旧互挤；26.3 的实际判定里 PUSH_OWN_TEAM 才是「同队不推」，
# EntitySelector.pushableBy：PUSH_OWN_TEAM + isAlliedTo → 不推；而 PUSH_OTHER_TEAMS 恰好相反（队友反而互相顶）
team modify bridge_red collisionRule pushOwnTeam
team modify bridge_blue color blue
team modify bridge_blue prefix {"text":"[蓝] ","color":"blue"}
team modify bridge_blue friendlyFire false
team modify bridge_blue collisionRule pushOwnTeam
# 只认真正参赛的人（生存/冒险）：这一 tick 里切成创造/旁观的人算观众，不发队色、不传送、不清背包
execute as @a[tag=br_red,gamemode=survival] run team join bridge_red @s
execute as @a[tag=br_red,gamemode=adventure] run team join bridge_red @s
execute as @a[tag=br_blue,gamemode=survival] run team join bridge_blue @s
execute as @a[tag=br_blue,gamemode=adventure] run team join bridge_blue @s

# to_red / to_blue 会把玩家切成冒险模式，所以第二条用 tag=!br_alive 兜住，避免同一人在同一 tick 被执行两遍
execute as @a[tag=br_red,tag=!br_alive,gamemode=survival] run function bridge:player/to_red
execute as @a[tag=br_red,tag=!br_alive,gamemode=adventure] run function bridge:player/to_red
execute as @a[tag=br_blue,tag=!br_alive,gamemode=survival] run function bridge:player/to_blue
execute as @a[tag=br_blue,tag=!br_alive,gamemode=adventure] run function bridge:player/to_blue
# 分队结果直接告诉每个人，避免「我到底在哪队」（只发给真的进场的人）
execute as @a[tag=br_red,tag=br_alive] run tellraw @s {"text":"[战桥] 你在红队。","color":"red"}
execute as @a[tag=br_blue,tag=br_alive] run tellraw @s {"text":"[战桥] 你在蓝队。","color":"blue"}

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
title @a actionbar {"text":"3","color":"gold","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"3 秒后开始","color":"gray"}]}
tellraw @a {"text":"[战桥] 对局即将开始，目标分 ","color":"gold","extra":[{"score":{"name":"target_goals","objective":"br_cfg"}},{"text":"。"}]}
