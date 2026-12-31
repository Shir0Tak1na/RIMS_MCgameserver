# 仅供 swon:lobby/finish 在消费统一报名名单并传送参赛者之后调用；状态 6 可从报名大厅立即发车；其余状态禁止重入
execute if score #state swon_state matches 1..5 run tellraw @a {"text":"[天弃之子] 当前已有一局正在运行。","color":"red"}
execute if score #state swon_state matches 1..5 run return 0
execute if score state rims_game matches 1..7 run tellraw @a {"text":"[天弃之子] PUBB 正在运行，请先结束该局。","color":"red"}
execute if score state rims_game matches 1..7 run return 0
execute if score state br_state matches 1..5 run tellraw @a {"text":"[天弃之子] 战桥正在运行，请先结束该局。","color":"red"}
execute if score state br_state matches 1..5 run return 0
execute if score state cp_state matches 1..6 run tellraw @a {"text":"[天弃之子] 色盲派对正在运行，请先结束该局。","color":"red"}
execute if score state cp_state matches 1..6 run return 0
execute if data storage swon:runtime active[0] run function swon:disaster/cleanup_all
# 26.3 的 @a 是全维度选的：判「人在场地里」必须 execute as … at @s if dimension swon:arena，
# 只写 execute in swon:arena 是筛不掉主世界的人的（之前一开就出冠军就是这么来的）。
# 只统计本轮由统一报名转成 swon_participant 且已成功传送进场内的玩家；未报名者即使人在场地维度也不计入
scoreboard players set #alive swon_tmp 0
execute as @a[tag=swon_participant,gamemode=survival] at @s if dimension swon:arena run scoreboard players add #alive swon_tmp 1
execute as @a[tag=swon_participant,gamemode=adventure] at @s if dimension swon:arena run scoreboard players add #alive swon_tmp 1
execute if score #alive swon_tmp matches ..0 run execute unless entity @a[tag=swon_participant] run tellraw @a {"text":"[天弃之子] 没有已报名的可参战玩家：请先 /function swon:join 报名，再由房主 /function swon:lobby 开启报名大厅或 /function swon:start 立即发车。","color":"red"}
execute if score #alive swon_tmp matches ..0 if entity @a[tag=swon_participant] run tellraw @a {"text":"[天弃之子] 有人报名但没进到场里：入场传送失败（多半是落点区块没加载）。用 /function probe:swon 看场地那一行，或重新报名后再发车。","color":"red"}
execute if score #alive swon_tmp matches ..0 run return 0
execute if score #alive swon_tmp matches 1.. run tellraw @a [{"text":"[天弃之子] 发车，参战 ","color":"green"},{"score":{"name":"#alive","objective":"swon_tmp"},"color":"aqua"},{"text":" 人。","color":"green"}]
# 本局名册与淘汰/返场候选计数：用于识别掉线未淘汰者并给重连宽限。
scoreboard players operation #roster swon_tmp = #alive swon_tmp
scoreboard players set #elim swon_tmp 0
scoreboard players set #pending swon_tmp 0
scoreboard players set #missing swon_tmp 0
scoreboard players set #dc_clock swon_tmp 0

# 保存将被灾害临时覆盖的全局状态；reset_world 只恢复本局快照
execute store result score #old_difficulty swon_tmp run difficulty
execute store result score #old_natural_regen swon_tmp run gamerule natural_health_regeneration
scoreboard players set #old_weather swon_tmp 0
execute in minecraft:overworld if predicate swon:weather/raining run scoreboard players set #old_weather swon_tmp 1
execute in minecraft:overworld if predicate swon:weather/thundering run scoreboard players set #old_weather swon_tmp 2
scoreboard players set #world_saved swon_tmp 1

function swon:trace_adapt/load
function trace:reset
# 新一局会话号：给本局参赛者写名单标记，重连的旧会话残留会被 cleanup_stale 清走。
scoreboard players add #swon_session rims_roster 1
execute as @a[tag=swon_participant] run scoreboard players operation @s rims_roster = #swon_session rims_roster
# 参赛身份只来自 finish 消费的通用报名名单（pending,game=4），不再自动吸纳场地维度里的路人
tag @a remove swon_alive
execute as @a[tag=swon_participant] at @s if dimension swon:arena run tag @s add swon_alive
# 入场时 enter_one 的落脚判定失败会留在冒险模式：这里补切生存，避免「人进来了却打不了、挖不了」
execute as @a[tag=swon_alive,gamemode=adventure] run gamemode survival @s
tag @a[tag=swon_alive] add trace_on
scoreboard players reset @a[tag=swon_alive] swon_deaths
scoreboard players reset @a[tag=swon_alive] swon_hurt
scoreboard players reset @a[tag=swon_alive] swon_hit
scoreboard players reset @a[tag=swon_alive] swon_att
scoreboard players set @a[tag=swon_alive] swon_ab_cd 0
tag @a remove swon_hit_recv
scoreboard players set @a[tag=swon_alive] swon_move 0
scoreboard players set @a[tag=swon_alive] swon_life 0
scoreboard players set #life_clock swon_tmp 0
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_walk = @s swon_walk
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_sprint = @s swon_sprint
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_swim = @s swon_swim
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_fly = @s swon_fly
scoreboard players set #next swon_id 0
execute as @a[tag=swon_alive] run function swon:player/assign_id
# 非参赛者清掉 trace_id：上一局残留的编号如果和场上某人相同，命中提示/记账会跑到观众头上
# 开局状态复位：生命/饱食/吸收/经验/药水/着火/属性（PUBB 同款）
execute as @a[tag=swon_alive] run function swon:player/reset_state
# 与 PUBB 对齐：保物品、清背包/装备/末影箱/鞘翅、清旧 advancement、清场地掉落物
# （大厅报名会清一次，但 swon:start 直开 / 手动进场没有大厅，必须在开局再兜一次）
function swon:gamerule/acquire
execute in swon:arena run kill @e[type=minecraft:item,distance=0..]
execute as @a[tag=swon_alive] run clear @s
execute as @a[tag=swon_alive] run clear @s minecraft:elytra
execute as @a[tag=swon_alive] run data modify entity @s EnderItems set value []
execute as @a[tag=swon_alive] run advancement revoke @s only swon:player/used_item
execute as @a[tag=swon_alive] run advancement revoke @s only swon:player/consumed_item
execute as @a[tag=swon_alive] run advancement revoke @s only swon:player/used_on_block
execute as @a[tag=swon_alive] run advancement revoke @s only swon:player/killed_player
# 换心链接读 trace_hp 快照：开局先刷一次，否则第一击的差值是 0（或负数）
execute as @a[tag=swon_alive] run function trace:flush
scoreboard players reset @a[tag=!swon_alive] trace_id
scoreboard players set #solo swon_tmp 0
execute if score #alive swon_tmp matches 1 run scoreboard players set #solo swon_tmp 1
scoreboard players set #solo_clock swon_tmp 0
scoreboard players set #solo_elapsed swon_tmp 0

# 本局会改场地（洪水/熔岩/地震）：先标脏，万一中途崩了下一局也会重建
scoreboard players set #map_dirty swon_map 1
scoreboard players set #phase swon_phase 1
scoreboard players set #state swon_state 1
# 开局先等跳伞者全部落地，再由 prepare_tick 启动固定 10 秒预备倒计时
scoreboard players set #timer swon_timer 0
scoreboard players set #prepare_wait swon_tmp 1
scoreboard players set #prepare_grace swon_tmp 40
scoreboard players set #main_expire swon_tmp 0
scoreboard players set #event_clock swon_tmp 0
scoreboard players set #damage_clock swon_tmp 0
function swon:ui/setup
# 入场：从场地上空降落（跳伞）
function swon:game/skydive
tellraw @a {"text":"[天弃之子] 入场：从空中降落到场地。","color":"aqua"}
execute in swon:arena run worldborder center 119.5 119.5
execute in swon:arena run worldborder set 239
scoreboard players set #border_target swon_tmp 239
execute as @a[tag=swon_alive] run title @s title {"text":"天弃之子","color":"dark_aqua","bold":true}
execute as @a[tag=swon_alive] run title @s subtitle [{"text":"等待落地 · 随后有 "},{"score":{"name":"cfg_transition","objective":"swon_cfg"}},{"text":" 秒预备时间","color":"yellow"}]
function swon:disaster/phase/prepare
# cue 2：游戏开始
function rims:music/swon_start
