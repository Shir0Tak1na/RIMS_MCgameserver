# ============================================================
# 通用报名/候场模块（rims:signup）
#   PUBB / 战桥 / 色盲派对 / 天弃之子 / FBO / Duel 六个小游戏共用的唯一报名/候场流程：
#   候场报名 → 开启报名倒计时 → 整秒播报 → 结束时校验人数 → 入场发车；天坑不在此列（随时直接进入）。
#   主报名位：rims_signup_pending + rims_signup_game（1=PUBB 2=战桥 3=色盲派对 4=天弃之子 5=FBO 7=Duel），rims_signup_role=1。
#   辅助报名位（目前仅 Duel 观战位使用）：同样带 rims_signup_pending + rims_signup_game=7，另记 rims_signup_role=2。
#   各玩法在入场时只把本玩法 pending(game) 的候场玩家转成自己的参赛/观战身份，不各自另设报名名单。
# ============================================================
scoreboard objectives add rims_signup dummy "RIMS Signup"
scoreboard objectives add rims_signup_game dummy "RIMS Signup Game"
scoreboard objectives add rims_signup_role dummy "RIMS Signup Role"
scoreboard objectives add rims_signup_seen dummy "RIMS Signup Seen"
# 参数与临时值（每次调用方通过 <game>:signup/limits 写入 #game/#min/#max；#role 由 join_player / join_aux 写入）
scoreboard players set #20 rims_signup 20
execute unless score #clock rims_signup matches 1.. run scoreboard players set #clock rims_signup 1
execute unless score #game rims_signup matches 0.. run scoreboard players set #game rims_signup 0
execute unless score #min rims_signup matches 0.. run scoreboard players set #min rims_signup 0
execute unless score #max rims_signup matches 0.. run scoreboard players set #max rims_signup 0
execute unless score #pending rims_signup matches 0.. run scoreboard players set #pending rims_signup 0
execute unless score #aux_pending rims_signup matches 0.. run scoreboard players set #aux_pending rims_signup 0
execute unless score #last_sec rims_signup matches 0.. run scoreboard players set #last_sec rims_signup 0
execute unless score #abort_silent rims_signup matches 0.. run scoreboard players set #abort_silent rims_signup 0
execute unless score #role rims_signup matches 1..2 run scoreboard players set #role rims_signup 1
# 迁移：旧版天坑（game=6）遗留的 pending 摘掉；Duel 现在合法使用 game=7。
execute as @a[tag=rims_signup_pending] unless score @s rims_signup_game matches 1..5 unless score @s rims_signup_game matches 7 run function rims:signup/consume
# 迁移：旧版统一报名只有主报名位，未写 role 的 pending 一律补成 1。
execute as @a[tag=rims_signup_pending] unless score @s rims_signup_role matches 1..2 run scoreboard players set @s rims_signup_role 1
# 升级/重载时在线候场者仍算在线（刷新到当前心跳）；旧版遗留的离线 pending 心跳保持 0，上线后会被释放。
execute as @a[tag=rims_signup_pending] run scoreboard players operation @s rims_signup_seen = #clock rims_signup
