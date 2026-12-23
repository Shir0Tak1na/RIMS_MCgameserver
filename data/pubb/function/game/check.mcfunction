# 每 tick：淘汰检测 → 存活人数 → 胜负判定
# 只在 state 4..5（对局 / 终局）和 7（死斗）时被 flow 调用
execute in pubb:arena run execute as @a[tag=alive,scores={rims_death=1..}] run function pubb:game/eliminate

# DEATHMATCH 虚空淘汰：地板被掏空后，跌到 min_y(-64) 以下 5 层（y <= -69）的存活者即刻淘汰。
# 直接走 eliminate，不经过时不我待/尸箱，保证「即刻」。
# 复用已有的 rims_py 存 Pos[1]*100（下一段 flow 会立刻用普通整数 y 覆盖它；
# 尸体箱/溯源用的是上一 tick 的值，不受影响）。
# 2026-12-19 实机 reload 报 pubb:game/check 第 10 行参数错：
# 曾误把这条写成 `store result score @s rims_py rims_game run ...`（多带了一个 objective 参数），
# 不是“新 objective 还没创建”——已去掉多余参数。
execute if score state rims_game matches 7 as @a[tag=alive] at @s if dimension pubb:arena store result score @s rims_py run data get entity @s Pos[1] 100
execute if score state rims_game matches 7 as @a[tag=alive,scores={rims_py=..-6900}] at @s if dimension pubb:arena run function pubb:game/eliminate

scoreboard players set alive rims_game 0
execute in pubb:arena run execute as @a[tag=alive] run scoreboard players add alive rims_game 1

# 全员阵亡：不看开局人数、也不等第一阶段，直接结束
# （否则单人测试 / 单人局里人死亡后对局会一直空转，只能手动 pubb:stop）
execute if score timer rims_game matches 200.. if score alive rims_game matches 0 run function pubb:game/draw

# 冠军判定：开局的 prepare / restricting area 期间也立即结算，不再等第一阶段或 10 秒。
# 排除 state 3（空投尚未开赛）；只保留多人开局的门槛，避免单人测试开局就弹 VICTORY。
# #match_live 仍是空投/炸弹等系统的「第一阶段已开始」标志，不改它。
execute if score #match_players rims_game matches 2.. if score state rims_game matches 4.. if score alive rims_game matches 1 run function pubb:game/win
