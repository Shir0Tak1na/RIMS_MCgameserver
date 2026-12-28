# 随机挑一个还没队标的参赛者补队，然后递归处理剩下的人
# 关键：sort=random。用固定遍历顺序的话「第一个进服的人永远去红队」，看起来就像没随机
# 递归上限跟随 max_players（至少 100，兼容不上调配置的旧 64/80 人流程），防标记异常时无限递归
scoreboard players set #limit br_tmp 100
execute if score max_players br_cfg > #limit br_tmp run scoreboard players operation #limit br_tmp = max_players br_cfg
scoreboard players add #pick br_tmp 1
execute if score #pick br_tmp > #limit br_tmp run tag @a remove br_need
execute if entity @a[tag=br_need] as @a[tag=br_need,limit=1,sort=random] run function bridge:game/split_one
execute if entity @a[tag=br_need] if score #pick br_tmp <= #limit br_tmp run function bridge:game/split_pick
