# Duel 报名候场只接受主世界：离开主世界后提示并释放该玩家的 Duel 候场（不影响其它玩法身份）。
# rims:tick 在 duel:arena 维度调用 duel:tick，必须 at @s 切到玩家所在维度再判断。
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=7}] at @s unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 离开主世界后观战/单挑候场已失效，请回到主世界重新报名。","color":"yellow"}
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=7}] at @s unless dimension minecraft:overworld run function rims:signup/consume
