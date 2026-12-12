# 人数均衡：两队差 >= 2 就把人多的一队挪一个过去，直到 |红-蓝| <= 1
# 由 start_impl 调用；不均衡时会自己排下一 tick 继续
execute if score #solo br_tmp matches 1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1
scoreboard players operation #diff br_tmp = #r br_tmp
scoreboard players operation #diff br_tmp -= #b br_tmp
# 红多 → 挪一个去蓝；蓝多 → 挪一个去红
execute if score #diff br_tmp matches 2.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches ..-2 run function bridge:game/move_to_red
# 还没拉平就下一 tick 继续
execute if score #diff br_tmp matches 2.. run schedule function bridge:game/balance 1t
execute if score #diff br_tmp matches ..-2 run schedule function bridge:game/balance 1t
