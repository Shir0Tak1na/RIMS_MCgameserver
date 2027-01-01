# 清掉所有在线玩家的 Duel 身份（空闲兜底 / 新局开始前使用；不动统一报名候场名单）。
execute as @a[tag=duel_fighter] run function duel:game/release_fighter
execute as @a[tag=duel_p1] run function duel:game/release_fighter
execute as @a[tag=duel_p2] run function duel:game/release_fighter
execute as @a[tag=duel_spec] run function duel:game/release_spec
