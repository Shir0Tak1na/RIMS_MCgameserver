# 人数均衡（同步，无 schedule）：一次调用内把 |红-蓝| 拉平到 <= 1
# 每次 move 让差值变化 2，所以按 2/4/6... 的阈值逐次触发即可，全部在同一个 tick 内完成
# 只在开局（split 之后）调用：此时带队标的人 = 真正参赛的人（观众队标已被 split 清掉）
# 不足 2 名参赛者时没有可均衡的对象（单人测试也不会被挪队）：用 #n（开局时的参赛人数）兜底，
# 不再用 #solo——那个标记一旦卡在 1，balance 与 check_players 会一起静默失效
execute if score #n br_tmp matches ..1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1
scoreboard players operation #diff br_tmp = #r br_tmp
scoreboard players operation #diff br_tmp -= #b br_tmp
# 红多：把 floor(diff/2) 人挪去蓝队；镜像处理蓝多
execute if score #diff br_tmp matches 2.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 4.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 6.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 8.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 10.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 12.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 14.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 16.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 18.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 20.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 22.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 24.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 26.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 28.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 30.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 32.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 34.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 36.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 38.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 40.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 42.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 44.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 46.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 48.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 50.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 52.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 54.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 56.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 58.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 60.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 62.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches 64.. run function bridge:game/move_to_blue
execute if score #diff br_tmp matches ..-2 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-4 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-6 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-8 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-10 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-12 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-14 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-16 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-18 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-20 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-22 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-24 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-26 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-28 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-30 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-32 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-34 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-36 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-38 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-40 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-42 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-44 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-46 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-48 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-50 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-52 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-54 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-56 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-58 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-60 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-62 run function bridge:game/move_to_red
execute if score #diff br_tmp matches ..-64 run function bridge:game/move_to_red
