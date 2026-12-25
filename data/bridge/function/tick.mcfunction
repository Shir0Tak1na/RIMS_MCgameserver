# 战桥每 tick 主循环：只在非空闲状态工作
execute unless score state br_state matches 1.. run return 0

# 伤害追溯的追踪名单跟着 br_alive 走（进局标上、死亡/respawn 期间撤掉、复活再标回来）；没有编号的人补一个
execute as @a[tag=br_alive,tag=!trace_on] run tag @s add trace_on
execute as @a[tag=trace_on,tag=!br_alive] run tag @s remove trace_on
execute as @a[tag=br_alive] unless score @s trace_id matches 1.. run function bridge:trace_adapt/assign
# 中途加入的人（只处理已经身处 bridge:arena 的无队标存活/冒险玩家）：
#   late_join=1 且在 建场/倒计时/对局（1..3）→ 自动补进人少的那队（game/late_join）
#   其余情况（late_join=0，或正在复位/结算 4..5）→ 场地内进观战，避免「透明玩家」
# 主世界及其他维度不再被自动招募或拉去观战。下面与 game/late_join 的 @a 都必须带 distance=0..：
# 无位置参数的 @a 是全维度选择器，仅靠 gamemode/tag 过滤挡不住场外玩家。
# 用 survival / adventure 两条，代替把 gamemode= 写两遍（同一键重复语义不可靠）；创造模式管理员不参与、也不被拉走
execute if score late_join br_cfg matches 1 if score state br_state matches 1..3 run function bridge:game/late_join
execute unless score late_join br_cfg matches 1 as @a[gamemode=survival,tag=!br_red,tag=!br_blue,distance=0..] run tag @s add br_spec
execute unless score late_join br_cfg matches 1 as @a[gamemode=adventure,tag=!br_red,tag=!br_blue,distance=0..] run tag @s add br_spec
execute if score late_join br_cfg matches 1 unless score state br_state matches 1..3 as @a[gamemode=survival,tag=!br_red,tag=!br_blue,distance=0..] run tag @s add br_spec
execute if score late_join br_cfg matches 1 unless score state br_state matches 1..3 as @a[gamemode=adventure,tag=!br_red,tag=!br_blue,distance=0..] run tag @s add br_spec
execute as @a[tag=br_spec,gamemode=!spectator] run tellraw @s {"text":"[战桥] 本局已开始，你现在是观战；下一局可以参赛。","color":"gray"}
execute as @a[tag=br_spec,gamemode=!spectator] run function bridge:player/to_spec
execute if score state br_state matches 1 run function bridge:game/build_tick
execute if score state br_state matches 2 run function bridge:game/countdown_tick
execute if score state br_state matches 3 run function bridge:game/play_tick
execute if score state br_state matches 4 run function bridge:game/reset_tick
execute if score state br_state matches 5 run function bridge:game/over_tick
