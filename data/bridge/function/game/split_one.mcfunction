# 把随机挑出来的这个人补进「人少的那队」（人数相同先红），并摘掉 br_need
# #r / #b 已由 count_one 数好，assign_red / assign_blue 每补一个人就加一 → 同一 tick 连补也持续均衡
execute unless entity @s[tag=br_red] unless entity @s[tag=br_blue] if score #r br_tmp <= #b br_tmp run function bridge:game/assign_red
execute unless entity @s[tag=br_red] unless entity @s[tag=br_blue] if score #r br_tmp > #b br_tmp run function bridge:game/assign_blue
tag @s remove br_need
