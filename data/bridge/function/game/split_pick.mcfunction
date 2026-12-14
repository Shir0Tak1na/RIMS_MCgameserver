# 随机挑一个还没队标的参赛者补队，然后递归处理剩下的人
# 关键：sort=random。用固定遍历顺序的话「第一个进服的人永远去红队」，看起来就像没随机
# 递归上限 #pick > 70：正常一次开局最多递归 64 层（人数上限），这里只是防止标记没被摘掉时无限递归
scoreboard players add #pick br_tmp 1
execute if score #pick br_tmp matches 71.. run tag @a remove br_need
execute if entity @a[tag=br_need] as @a[tag=br_need,limit=1,sort=random] run function bridge:game/split_one
execute if entity @a[tag=br_need] if score #pick br_tmp matches ..70 run function bridge:game/split_pick
