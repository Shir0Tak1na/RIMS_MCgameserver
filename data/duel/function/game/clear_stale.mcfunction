# 对局中只清理不是本局身份的在线玩家（例如掉线重连回到旧位置的上一局选手/观战者）。
execute as @a[tag=duel_fighter] unless score @s duel_match = #match duel_tmp run function duel:game/release_fighter
execute as @a[tag=duel_p1] unless score @s duel_match = #match duel_tmp run function duel:game/release_fighter
execute as @a[tag=duel_p2] unless score @s duel_match = #match duel_tmp run function duel:game/release_fighter
execute as @a[tag=duel_spec] unless score @s duel_match = #match duel_tmp run function duel:game/release_spec
