# 幂等停止：还原场地、清理状态、送回准备区
function rims:music/stop
schedule clear bridge:debug/build_now
schedule clear bridge:game/balance
schedule clear bridge:debug/restore_now
execute if score #ready br_tmp matches 1 run function bridge:arena/restore
function bridge:arena/forceload_off

# 只有真正开打后（state 3..5）的队员/观战者才送回大厅并恢复模式。
# 报名/备场期间（state 1..2）玩家仍在主世界，预选队标可能还在身上，不能当成参赛者清包传送。
execute if score state br_state matches 3..5 as @a[tag=br_red] run function bridge:player/to_lobby
execute if score state br_state matches 3..5 as @a[tag=br_blue] run function bridge:player/to_lobby
# 中途加入的观战者也要送回大厅并恢复模式，否则会永久留在旁观
execute if score state br_state matches 3..5 as @a[tag=br_spec] run function bridge:player/to_lobby
# 例外：mode2 直开/start/test 在 prepare 时就已经把全体生还者清包、切冒险、拉到等待区；
# 此时即使在 state1 建桥或 state2 倒计时中停止，也必须把他们恢复回大厅，否则会卡在冒险模式+空背包。
# mode1 报名期间没有这一步，因此不能按预选队标对未报名者执行 to_lobby。
execute if score state br_state matches 1..2 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 2 if score plan_mode rims_plan matches 2 as @a[tag=br_red] run function bridge:player/to_lobby
execute if score state br_state matches 1..2 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 2 if score plan_mode rims_plan matches 2 as @a[tag=br_blue] run function bridge:player/to_lobby
execute if score state br_state matches 1..2 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 2 if score plan_mode rims_plan matches 2 as @a[tag=br_spec] run function bridge:player/to_lobby
# 兜底：万一有人还留在场地维度里（迟到观众 / 刚复活的人）
function rims:dim/evacuate

team remove bridge_red
team remove bridge_blue
tag @a remove br_red
tag @a remove br_blue
tag @a remove br_alive
# 伤害追溯的追踪标（br_alive 已经清空，这里再兜一次，防止有人在场地外还留着）
tag @a remove trace_on
tag @a remove br_respawning
tag @a remove br_scored
tag @a remove br_spec
tag @a remove br_need

gamerule keep_inventory false
gamerule pvp true
gamerule immediate_respawn true

scoreboard players set state br_state 0
# 把分队/守卫用的旗子全部压回初值：残留的 #test / #n / #r / #b 会让下一局的分队与判负判断错位
scoreboard players set #test br_tmp 0
scoreboard players set #n br_tmp 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
scoreboard players set #diff br_tmp 0
scoreboard players set #side br_tmp 0
scoreboard players set #lock br_tmp 0
scoreboard players set #overtime br_tmp 0
scoreboard players set #reset br_tmp 0
scoreboard players set #over br_tmp 0
scoreboard players set 红队 br_score 0
scoreboard players set 蓝队 br_score 0
scoreboard players set timer br_time 0
function bridge:ui/cleanup
execute unless score #abort_silent rims_signup matches 1 run tellraw @a {"text":"[战桥] 已停止并返回准备区。","color":"yellow"}
