# 单个参赛者入场（@s = 玩家，来源维度不限）
# 关键点 1：tp 之前要把落点区块加载起来 —— 上一局 finish 会释放 forceload，区块卸载后
#   positioned over / tp 会失败，人留在主世界；以前就是这么「报名成功但发车说没人」的。
# 关键点 2：判定一律先 at @s 把命令来源挪到玩家身上，才能确认真换了维度（否则读的是调用者的维度）。
tag @s remove swon_in_arena
execute in swon:arena run forceload add 96 96 143 143
execute in swon:arena positioned 119.5 319 119.5 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 180 0
# 传送后：人在场地里、且脚下是实心（不是空气/洞穴空气/虚空空气）才算落地成功
execute at @s if dimension swon:arena unless block ~ ~-1 ~ minecraft:air unless block ~ ~-1 ~ minecraft:cave_air unless block ~ ~-1 ~ minecraft:void_air run tag @s add swon_in_arena
execute at @s if entity @s[tag=swon_in_arena] run spawnpoint @s ~ ~ ~
# 进场即切生存：报名时是冒险（防止在等待区破坏），真正上场要能打人、能挖方块
execute at @s if entity @s[tag=swon_in_arena] run gamemode survival @s
execute at @s unless entity @s[tag=swon_in_arena] run function swon:dim/enter_fail
