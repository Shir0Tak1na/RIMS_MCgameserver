# ============================================================
# PUBB（PlayerUnknown's BattleBlock）—— 对局初始化
# 由 rims:load 分发调用
# 计分板 objectives 名称沿用 rims_* 前缀（改名会清零存档里的分数）
# ============================================================
# 轰炸 TNT 的橙色发光队伍（team color 里没有纯橙，gold 最接近，粒子再补橙色）
team add bomb_glow
team modify bomb_glow color gold

# 创建 /trigger 帮助入口，普通玩家（非 op）也能看索引
scoreboard objectives add rims_help trigger
tellraw @a {"text":"输入 /trigger rims_help set 1 查看全部命令索引","color":"#95ffe9"}

# 空投（跳伞）系统的计分板。配置只在第一次写入，之后 /reload 不会覆盖你的调参
scoreboard objectives add rims_drop dummy "RIMS Drop"
execute unless score drop_cfg rims_drop matches 1.. run function pubb:drop/config

# 对局总控：state 0 空闲 / 1 清场 / 2 建图 / 3 空投 / 4 对局 / 5 终局
scoreboard objectives add rims_game dummy "RIMS Game"
# mapgen 板在 load 就建好：flow 每 tick 会读 mg_autostart，避免首局建图前读不到目标
scoreboard objectives add mapgen dummy "MapGen"
# 诸葛连弩弹匣
scoreboard objectives add rims_ammo dummy "RIMS Ammo"
# 尸体桶与即时复活仅在对局中接管（经 rims:gamerule 快照服主原值，空闲重载不覆盖）
execute if score state rims_game matches 3..7 run function pubb:gamerule/acquire
execute unless score state rims_game matches 3..7 run function pubb:gamerule/release
# 清掉上一次 reload/中止时残留的发光标记
execute in pubb:arena run kill @e[tag=lootglow]
execute in pubb:arena run kill @e[tag=cp_glow]
# safe_zone 统一在 load 创建；pubb:zone/reset 只清分不删目标，避免阶段函数 unknown objective
scoreboard objectives add safe_zone dummy "Safe Zone"
# 新毒圈权威区域与玩家暴露数据（zone_state 仅 zone 模块可写；zone_calc 为临时/常量）
scoreboard objectives add zone_state dummy "PUBB Zone State"
scoreboard objectives add zone_calc dummy "PUBB Zone Scratch"
scoreboard objectives add zone_exposure dummy "PUBB Zone Exposure"
scoreboard objectives add zone_join dummy "PUBB Zone Match"
scoreboard objectives add zone_id dummy "PUBB Zone Match Counter"
# 异色皮革 / 无限方块 / 无限桶用的辅助计分板
scoreboard objectives add tint_hp dummy
scoreboard objectives add inf_guard dummy
scoreboard objectives add inf_last dummy
# 空投系统临时计分板：统一在 load 创建（空投函数只清数值、不再建板）
scoreboard objectives add drop_info dummy "Drop_Info"
scoreboard players set #objdrop drop_info 1
# 可自定义参数（默认值只在缺失时写入）
function pubb:cfg/init
scoreboard objectives add rims_death deathCount "RIMS Deaths"
scoreboard objectives add rims_death_last dummy "RIMS Last Death"
function pubb:hud/setup
execute unless score game_cfg rims_game matches 1.. run scoreboard players set state rims_game 0
execute unless score game_cfg rims_game matches 1.. run scoreboard players set game_cfg rims_game 1
# 空闲状态把空投冷却置为 -1，避免新世界 drop_wait 未初始化时第一 tick 误触发空投
execute if score state rims_game matches 0 unless score drop_active rims_drop matches 1 run scoreboard players set drop_wait rims_drop -1
# 击杀信息系统
scoreboard objectives add rims_kf dummy "RIMS Killfeed"
scoreboard objectives add rims_pid dummy "RIMS PID"
scoreboard objectives add kf_hp dummy "KF HP"
scoreboard objectives add kf_attacker dummy "KF Attacker"
scoreboard objectives add kf_dmg dummy "KF Damage"
scoreboard objectives add kf_last dummy "KF Last"
scoreboard objectives add kf_hit dummy "KF Hit"
scoreboard objectives add kf_recent_k dummy "KF Recent"
data modify storage pubb:kf cause set value "未知"
scoreboard objectives add inf_snow dummy "Inf Snow"
scoreboard objectives add inf_code dummy "Inf Block Code"
# 无限物品各自的待补回状态：分类隔离，使用其他无限物品不会覆盖还在排队的补回
scoreboard objectives add inf_bucket dummy "Inf Bucket"
scoreboard objectives add inf_milk dummy "Inf Milk"
scoreboard objectives add inf_wind dummy "Inf Wind Charge"
scoreboard objectives add inf_boat dummy "Inf Boat"
scoreboard objectives add inf_block dummy "Inf Block"
scoreboard objectives add inf_ladder dummy "Inf Ladder"
scoreboard objectives add inf_web dummy "Inf Web"
# 追踪指针状态（延迟一拍原地补回与指向更新，防满包吞物品与多玩家同 tick 串位）
scoreboard objectives add tracker_state dummy
scoreboard objectives add tracker_slot dummy
scoreboard objectives add tracker_tx dummy
scoreboard objectives add tracker_ty dummy
scoreboard objectives add tracker_tz dummy
scoreboard objectives add rims_px dummy
scoreboard objectives add rims_py dummy
scoreboard objectives add rims_pz dummy
scoreboard objectives add cp_scan dummy "CP Scan"
# 伤害数字 / 属性面板
scoreboard objectives add rims_dmg dummy "RIMS Damage"
# 结算排行榜：rk = 名次（比他高的人数），rk_i/rk_t = 显示的整数段与十分位
scoreboard objectives add rk dummy "Rank"
scoreboard objectives add rk_i dummy "Rank Int"
scoreboard objectives add rk_t dummy "Rank Tenth"
scoreboard objectives add rims_hp_last dummy "RIMS HP Last"
# 伤害追溯（pubb:trace_adapt）—— 通用层 trace: 的 objectives / 常量 / 清零在 trace:load 里，
# 这里只做 PUBB 侧的接线：伤害类型文案从 pubb:kf 取，自制武器名、飘字、淘汰公示各自挂过去
# 仅 PUBB 真正占用对局时写适配；空闲 /reload 不能覆盖战桥等其它玩法的追溯钩子
execute if score state rims_game matches 1..7 run function pubb:trace_adapt/load
scoreboard objectives add rims_stats_vals dummy "RIMS Stats"
scoreboard objectives add rims_stats trigger "RIMS Stats Panel"
scoreboard objectives add rims_buff dummy "RIMS Buff"
scoreboard objectives add mushroom_expire dummy "RIMS Mushroom"
scoreboard players set #100 rims_dmg 100
scoreboard players set #10 rims_dmg 10
scoreboard players set #100 rims_stats_vals 100
scoreboard players set #10 rims_stats_vals 10
# 千分位：属性面板用 stats/format3（÷1000 → i.t），这个常量原来靠 attack_panel 现场写，改到 load 里统一给
scoreboard players set #1000 rims_stats_vals 1000
advancement revoke @a only pubb:player/use_tracker
advancement revoke @a only pubb:player/use_wanted
advancement revoke @a only pubb:player/use_grow_mushroom
advancement revoke @a only pubb:player/use_shrink_mushroom
advancement revoke @a only pubb:player/mushroom_hurt_player
advancement revoke @a only pubb:player/mushroom_attack
function pubb:ext/load
function pubb:loot/runtime/load
# PUBB 不使用原版世界边界：启动/重载时把 arena 的边界固定到极远，清除可能残留的可见旧边界。
execute in pubb:arena run worldborder set 10000000
execute in pubb:arena run worldborder center 0 0
execute in pubb:arena run worldborder damage amount 0
# 旧版进行中对局（无新区域初始化标记）不做热迁移：直接停止并按流程重置
function pubb:zone/legacy_stop
