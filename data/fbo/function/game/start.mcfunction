# 对局开始。只操作 FBO 自己的计分板、标签、玩家和 fbo:arena。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
# 报名阶段只能由 rims:plan/enter 在倒计时归零后发车，避免绕过 60 秒报名。
execute if score #state fbo_state matches 2 run tellraw @a {"text":"[FBO] 报名进行中，请等待倒计时结束或先取消报名。","color":"red"}
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 3 run tellraw @a {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0

# 全局互斥直调守卫：若不是从 FBO 自己的 rims:plan/enter 进来，先查 plan_phase 与 rims:plan/taken。
scoreboard players set #in_fbo_enter fbo_tmp 0
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 4 run scoreboard players set #in_fbo_enter fbo_tmp 1
execute if score #in_fbo_enter fbo_tmp matches 0 if score plan_phase rims_plan matches 1..5 run tellraw @a [{"text":"[RIMS] 已有一场开场计划在进行（玩法 ","color":"red"},{"score":{"name":"plan_game","objective":"rims_plan"}},{"text":"）。先等它结束，或用占用中那个玩法的 stop 命令中止。","color":"red"}]
execute if score #in_fbo_enter fbo_tmp matches 0 if score plan_phase rims_plan matches 1..5 if score #wipe_done fbo_tmp matches 1 in fbo:arena run function fbo:arena/release_chunks
execute if score #in_fbo_enter fbo_tmp matches 0 if score plan_phase rims_plan matches 1..5 if score #wipe_done fbo_tmp matches 1 run scoreboard players set #wipe_done fbo_tmp 0
execute if score #in_fbo_enter fbo_tmp matches 0 if score plan_phase rims_plan matches 1..5 run return 0
execute if score #in_fbo_enter fbo_tmp matches 0 run scoreboard players set req_game rims_plan 5
execute if score #in_fbo_enter fbo_tmp matches 0 run scoreboard players set req_force rims_plan 0
execute if score #in_fbo_enter fbo_tmp matches 0 run function rims:plan/taken
execute if score #in_fbo_enter fbo_tmp matches 0 if score #busy rims_plan matches 1 run tellraw @a [{"text":"[RIMS] 已有对局或开场在进行（玩法 ","color":"red"},{"score":{"name":"#busy_id","objective":"rims_plan"}},{"text":"）。先结束它（用那个玩法的 stop 命令），再开这一局。","color":"red"}]
execute if score #in_fbo_enter fbo_tmp matches 0 if score #busy rims_plan matches 1 if score #wipe_done fbo_tmp matches 1 in fbo:arena run function fbo:arena/release_chunks
execute if score #in_fbo_enter fbo_tmp matches 0 if score #busy rims_plan matches 1 if score #wipe_done fbo_tmp matches 1 run scoreboard players set #wipe_done fbo_tmp 0
execute if score #in_fbo_enter fbo_tmp matches 0 if score #busy rims_plan matches 1 run return 0

# 人数校验统一读取 rims_signup 的在线报名人数（调试直开时 min_players 临时为 1，仍只统计 FBO 报名者）。
function fbo:signup/limits
function rims:signup/count
scoreboard players operation #pending fbo_tmp = #pending rims_signup
execute if score #pending fbo_tmp < min_players fbo_cfg run tellraw @a [{"text":"[FBO] 人数不足：至少需要 ","color":"red"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 名候场玩家，当前 ","color":"red"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人。","color":"red"}]
execute if score #pending fbo_tmp < min_players fbo_cfg if score #in_fbo_enter fbo_tmp matches 1 run function fbo:game/abort_start
execute if score #pending fbo_tmp < min_players fbo_cfg if score #wipe_done fbo_tmp matches 1 run function fbo:game/abort_start
execute if score #pending fbo_tmp < min_players fbo_cfg run return 0
execute if score #pending fbo_tmp > max_players fbo_cfg run tellraw @a {"text":"[FBO] 候场人数超过 max_players 上限。","color":"red"}
execute if score #pending fbo_tmp > max_players fbo_cfg if score #in_fbo_enter fbo_tmp matches 1 run function fbo:game/abort_start
execute if score #pending fbo_tmp > max_players fbo_cfg if score #wipe_done fbo_tmp matches 1 run function fbo:game/abort_start
execute if score #pending fbo_tmp > max_players fbo_cfg run return 0

# 若绕过 rims:plan 直接调用 fbo:game/start 且尚未清场，启动分 tick 清场并由回调重新进入。
execute unless score #wipe_done fbo_tmp matches 1 run scoreboard players set #state fbo_state 3
execute unless score #wipe_done fbo_tmp matches 1 run scoreboard players set #wipe_mode fbo_tmp 3
execute unless score #wipe_done fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"正在清理竞技场并准备发车...","color":"gray"}]
execute unless score #wipe_done fbo_tmp matches 1 run function fbo:arena/wipe_start
execute unless score #wipe_done fbo_tmp matches 1 run return 0
# 消费本次清场完成标志
scoreboard players set #wipe_done fbo_tmp 0

# 地图接口：把 map 配置解析成已注册的地图，并让地图 meta 设置淘汰线等参数。
function fbo:map/resolve
execute unless score #map_ok fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"red","bold":true},{"text":"地图解析失败（无可用已注册地图），已中止发车；候场名单保留在主世界。","color":"red"}]
execute unless score #map_ok fbo_tmp matches 1 run function fbo:game/abort_start
execute unless score #map_ok fbo_tmp matches 1 run return 0

# 擂台只在 fbo:arena 内重建，与主世界和其他玩法完全隔离。
# 新维度没有常驻区块，必须先 forceload，否则 fill / tp 找不到落点。
execute in fbo:arena run function fbo:arena/reserve_chunks
# 地图接口：只有当前选中的地图会执行 build；成功时须置 #build_ok=1。
scoreboard players set #build_ok fbo_tmp 0
scoreboard players set #wool_has_bounds fbo_tmp 0
execute in fbo:arena run function #fbo:map/build
execute unless score #build_ok fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"red","bold":true},{"text":"地图建造失败，已中止发车；候场名单保留在主世界。","color":"red"}]
execute unless score #build_ok fbo_tmp matches 1 run function fbo:game/abort_start
execute unless score #build_ok fbo_tmp matches 1 run return 0

# 清掉建图可能产生的掉落物/箭，再进入统一发装流程。
execute in fbo:arena run function fbo:arena/clear_drops

scoreboard players set #slot fbo_tmp 0
scoreboard players set #elapsed fbo_tmp 0
scoreboard players set #kit_timer fbo_tmp 0
scoreboard players set #arrow_timer fbo_tmp 0
scoreboard players set #pearl_timer fbo_tmp 0
scoreboard players set #alive fbo_tmp 0
scoreboard players set #roster fbo_tmp 0
scoreboard players operation #mode fbo_tmp = mode fbo_cfg
# mode=2（random）在本局发车时随机抽取 to_death(0) 或 to_top(1)；后续只读取已确定的 #mode。
execute if score #mode fbo_tmp matches 2 store result score #mode fbo_tmp run random value 0..1
# 参赛身份只来自统一报名名单：发车瞬间仍是 FBO 报名者的在线玩家转为参赛者，其他玩法/未报名者不参赛。
# 每局递增 session，先清掉在线玩家身上的上一局残留，再把本局报名者写进新 session。
scoreboard players add #fbo_session rims_roster 1
execute as @a[tag=fbo_participant] unless score @s rims_roster = #fbo_session rims_roster run function fbo:cleanup_stale_one
execute as @a[tag=fbo_alive] unless score @s rims_roster = #fbo_session rims_roster run function fbo:cleanup_stale_one
tag @a[tag=rims_signup_pending,scores={rims_signup_game=5}] add fbo_participant
execute as @a[tag=fbo_participant] run scoreboard players operation @s rims_roster = #fbo_session rims_roster
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=5}] run function rims:signup/consume
tag @a[tag=fbo_participant] add fbo_alive
execute store result score #roster fbo_tmp run execute if entity @a[tag=fbo_participant]
execute as @a[tag=fbo_participant,sort=random] run function fbo:lobby/assign_slot
execute as @a[tag=fbo_participant] run function fbo:player/prepare
function fbo:lobby/enter
execute as @a[tag=fbo_alive] run function fbo:player/equip
# 开局 2 秒的缓慢 IV（amplifier 3）与失明（amplifier 0）；只在发车时给一次，不进入复活补装流程。
execute as @a[tag=fbo_alive] run effect give @s minecraft:slowness 2 3 true
execute as @a[tag=fbo_alive] run effect give @s minecraft:blindness 2 0 true
execute as @a[tag=fbo_participant] run function fbo:mode/prepare_player

execute store result score #alive fbo_tmp run execute if entity @a[tag=fbo_alive]
scoreboard players set #state fbo_state 1
execute if score #mode fbo_tmp matches 1 run function fbo:mode/start_top
schedule function fbo:game/tick 1t
execute if score #mode fbo_tmp matches 0 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"模式：","color":"gray"},{"text":"to_death","color":"gold","bold":true},{"text":" — 最后存活者获胜。","color":"green"}]
execute if score #mode fbo_tmp matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"模式：","color":"gray"},{"text":"to_top","color":"gold","bold":true},{"text":" — 限时 ","color":"green"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜；把对手打下虚空者得 1 分。","color":"green"}]
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"Force Back Others 开始！存活 ","color":"green"},{"score":{"name":"#alive","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人。","color":"green"}]
execute if score #mode fbo_tmp matches 0 run tellraw @a [{"text":"用击退木棍和冲击弓把其他人送下擂台；羊毛可搭桥挡箭，但放置约 5 秒后消失，效率 V 剪刀可提前拆羊毛，天上会掉落箭和末影珍珠，每分钟补齐缺失的装备。掉到擂台下方淘汰线以下即出局（默认地图为 y=56）。","color":"gray"}]
execute if score #mode fbo_tmp matches 1 run tellraw @a [{"text":"用击退木棍和冲击弓把其他人送下擂台；掉到淘汰线以下会立即满状态复活（默认地图为 y=56）。把对手打下虚空的人 +1 分，时间到时分最高者获胜；羊毛可搭桥挡箭但约 5 秒后消失，可用剪刀提前拆；天上会掉落箭和末影珍珠。","color":"gray"}]
execute if score #debug fbo_tmp matches 1 if score #mode fbo_tmp matches 0 run tellraw @a [{"text":"[FBO 调试] ","color":"light_purple","bold":true},{"text":"to_death：固定 10 秒后判定调用者获胜。","color":"yellow"}]
execute if score #debug fbo_tmp matches 1 if score #mode fbo_tmp matches 1 run tellraw @a [{"text":"[FBO 调试] ","color":"light_purple","bold":true},{"text":"to_top：固定 20 秒，调用者已自动获得 1 分；本调试局只有调用者可以得分。","color":"yellow"}]
execute as @a[tag=fbo_participant] run title @s title {"text":"Force Back Others","color":"aqua","bold":true}
execute if score #mode fbo_tmp matches 0 as @a[tag=fbo_participant] run title @s subtitle {"text":"把对手击落擂台！","color":"yellow"}
execute if score #mode fbo_tmp matches 1 as @a[tag=fbo_participant] run title @s subtitle {"text":"限时积分 · 击落对手得 1 分！","color":"yellow"}
function fbo:event/on_start
