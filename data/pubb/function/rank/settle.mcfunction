# 本局结算排行榜：总输出 / 总承伤（承伤含摔落、岩浆这类非玩家伤害）
# 名次 = 「比我高的人数」，不需要排序算法；同分并列
tellraw @a {"text":"══════ 本局结算 ══════","color":"gold","bold":true}
scoreboard players set @a[tag=pubb_ranked] rk 0
# 先给所有人建 0 分：从没造成过伤害的人 trace_out 根本不存在，
# 名次算法是「比我高的人数」，没有分数的人会与第一名并列（实测出现过两个 #1）
scoreboard players add @a[tag=pubb_ranked] trace_out 0
scoreboard players add @a[tag=pubb_ranked] trace_in 0
execute as @a[tag=pubb_ranked] run function pubb:rank/out_one
execute as @a[tag=pubb_ranked] run function pubb:rank/fmt_out
tellraw @a {"text":"│ 输出（对玩家造成）","color":"yellow"}
execute as @a[tag=pubb_ranked,scores={rk=0}] run tellraw @a [{"text":"│  #1 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
execute as @a[tag=pubb_ranked,scores={rk=1}] run tellraw @a [{"text":"│  #2 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
execute as @a[tag=pubb_ranked,scores={rk=2}] run tellraw @a [{"text":"│  #3 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
scoreboard players set @a[tag=pubb_ranked] rk 0
execute as @a[tag=pubb_ranked] run function pubb:rank/in_one
execute as @a[tag=pubb_ranked] run function pubb:rank/fmt_in
tellraw @a {"text":"│ 承伤（含非玩家伤害）","color":"yellow"}
execute as @a[tag=pubb_ranked,scores={rk=0}] run tellraw @a [{"text":"│  #1 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
execute as @a[tag=pubb_ranked,scores={rk=1}] run tellraw @a [{"text":"│  #2 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
execute as @a[tag=pubb_ranked,scores={rk=2}] run tellraw @a [{"text":"│  #3 ","color":"yellow"},{"selector":"@s","color":"white"},{"text":" ","color":"gray"},{"score":{"name":"@s","objective":"rk_i"}},{"text":"."},{"score":{"name":"@s","objective":"rk_t"}}]
tellraw @a {"text":"════════════════════","color":"gold","bold":true}
