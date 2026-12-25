# 开局分队（同步，一次调用内完成，不依赖 schedule）
# 候选名单由调用方通过 br_candidate 指定：
#   mode 2 直开：全体生存/冒险；mode 1 报名：仅报名成功的 pending 玩家。
#   非候选者的陈旧队标先清掉，绝不参与计数/均衡；候选者保留手动预选队标，
#   没队标的随机补进人少的那队（split_pick），auto_balance=1 再拉平到差 <= 1。
#   继承原规则 1~5，但“谁是候选”统一由调用方给出，避免把未报名玩家拉进局。
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
tag @a[tag=!br_candidate] remove br_red
tag @a[tag=!br_candidate] remove br_blue
execute as @a[tag=br_candidate] run function bridge:game/count_one

# 第 2 遍：随机挑人补进人少的那队
tag @a remove br_need
execute as @a[tag=br_candidate,tag=!br_red,tag=!br_blue] run tag @s add br_need
scoreboard players set #pick br_tmp 0
function bridge:game/split_pick

# 可选：拉平到 |红-蓝| <= 1
execute if score auto_balance br_cfg matches 1 run function bridge:game/balance

# auto_balance=0 也至少保证两队都有人
execute if score auto_balance br_cfg matches 0 if score #r br_tmp matches 2.. if score #b br_tmp matches 0 run function bridge:game/move_to_blue
execute if score auto_balance br_cfg matches 0 if score #b br_tmp matches 2.. if score #r br_tmp matches 0 run function bridge:game/move_to_red
tag @a remove br_candidate
