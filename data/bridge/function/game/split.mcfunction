# 开局分队（同步，一次调用内完成，不依赖 schedule）
# 规则：
#   1) 创造 / 旁观 = 观众：清掉身上的陈旧队标，不计人数、也不会被拉进赛场
#   2) 已经带队标的人（手动 join/red|blue、上一局残留）保留原队
#   3) 没队标的人「随机」补进人少的那队 → 谁去哪队是随机的，人数永远不出现 0:N（奇数就是 ceil/floor）
#      先数完所有已有队标（count_one），再用 sort=random 一个个随机挑人（split_pick）
#      用固定遍历顺序的话，第一个进服的人永远去红队 —— 看起来就跟没随机一样
#   4) auto_balance=1（默认）再跑一次 balance 拉平到差 <= 1
#      auto_balance=0 时保留人数不等（手动的 3v2 也原样保留），但仍然保证两队都有人
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0

# 1) 观众身上的陈旧队标会被 balance / check_players 当成队员（「红队 1 人」其实是创造模式管理员），先清掉
execute as @a[gamemode=creative,tag=br_red] run tag @s remove br_red
execute as @a[gamemode=creative,tag=br_blue] run tag @s remove br_blue
execute as @a[gamemode=spectator,tag=br_red] run tag @s remove br_red
execute as @a[gamemode=spectator,tag=br_blue] run tag @s remove br_blue

# 2) 第 1 遍：只数已有队标（只认生存/冒险）
execute as @a[gamemode=survival] run function bridge:game/count_one
execute as @a[gamemode=adventure] run function bridge:game/count_one

# 3) 第 2 遍：随机挑人补进人少的那队
#    先给没队标的人打 br_need，再每轮随机挑一个（sort=random）→「谁去哪队」是随机的，
#    「人数」仍由人少的那队优先来保证：2 人随机 1v1、5 人随机 3v2
tag @a remove br_need
execute as @a[gamemode=survival,tag=!br_red,tag=!br_blue] run tag @s add br_need
execute as @a[gamemode=adventure,tag=!br_red,tag=!br_blue] run tag @s add br_need
scoreboard players set #pick br_tmp 0
function bridge:game/split_pick

# 4) 可选：拉平到 |红-蓝| <= 1
execute if score auto_balance br_cfg matches 1 run function bridge:game/balance

# 5) auto_balance=0 也至少保证两队都有人：一边 0 人、另一边 >= 2 时挪一个过去
#    （例如上一局崩溃后全员都留着同一个队标：全员一队不是「不平均」，是没法开局）
execute if score auto_balance br_cfg matches 0 if score #r br_tmp matches 2.. if score #b br_tmp matches 0 run function bridge:game/move_to_blue
execute if score auto_balance br_cfg matches 0 if score #b br_tmp matches 2.. if score #r br_tmp matches 0 run function bridge:game/move_to_red
