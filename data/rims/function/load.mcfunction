# 单条 /fill、/clone 的方块上限。mapgen 一次要清 240x255x240（约 1470 万格），
# 默认 32768 会让整条命令静默失败，所以开局先把上限抬上去。
# 26.3 起这条规则改名了：旧 id commandModificationBlockLimit 已经不认，写了会让整个 load 函数解析失败
gamerule max_block_modifications 20000000
# 轰炸 TNT 的橙色发光队伍（team color 里没有纯橙，gold 最接近，粒子再补橙色）
team add bomb_glow
team modify bomb_glow color gold
# keep_inventory 按对局状态在下面设置
tellraw @a {"text": "using /function rims:en_intro or rims:jp_intro to read different languages.","color": "#f1ff52"}

tellraw @a {"text": "由凌泷泷提供技术支持和更新.", "color": "#f2a4e5","italic":false}
tellraw @a {"text": "主要用于实现Minecraft的小游戏系统即插即用.", "color": "#4f8277"}
tellraw @a {"text": "反馈邮箱3090454831@qq.com", "color": "white"}

tellraw @a {"text": "The R.I.M.S. has loaded.", "color": "#95ffe9","bold":true}
tellraw @a {"text": "域栊™集成处理程式 已就绪.", "color": "#95ffe9","bold":false}
tellraw @a {"text": "R.I.M.S. 準備完了.", "color": "#95ffe9", "bold": true}
tellraw @a {"text": "当前版本Latest,2026/12/12,ver0.6.1","color": "#1fffa5"}

# 侧边栏状态面板
# 侧边栏初始化挪到 objective 创建之后

# 创建 /trigger 帮助入口，普通玩家（非 op）也能看索引
scoreboard objectives add rims_help trigger
tellraw @a {"text":"输入 /trigger rims_help set 1 查看全部命令索引","color":"#95ffe9"}

# 空投（跳伞）系统的计分板。配置只在第一次写入，之后 /reload 不会覆盖你的调参
scoreboard objectives add rims_drop dummy "RIMS Drop"
execute unless score drop_cfg rims_drop matches 1.. run function rims:drop/config

# 对局总控：state 0 空闲 / 1 清场 / 2 建图 / 3 空投 / 4 对局 / 5 终局
scoreboard objectives add rims_game dummy "RIMS Game"
# mapgen 板在 load 就建好：flow 每 tick 会读 mg_autostart，避免首局建图前读不到目标
scoreboard objectives add mapgen dummy "MapGen"
# 诸葛连弩弹匣
scoreboard objectives add rims_ammo dummy "RIMS Ammo"
# 尸体桶只在开局后生效：对局中保持背包，非对局正常掉落
execute if score state rims_game matches 3..7 run gamerule keep_inventory true
execute unless score state rims_game matches 3..7 run gamerule keep_inventory false
# 生命值归零后不弹死亡界面：立刻原地复活，再由 eliminate 切成旁观
gamerule immediate_respawn true
# 清掉上一次 reload/中止时残留的发光标记
kill @e[tag=lootglow]
kill @e[tag=cp_glow]
# safe_zone 统一在 load 创建；zreset 只清分不删目标，避免阶段函数 unknown objective
scoreboard objectives add safe_zone dummy "Safe Zone"
# 异色皮革 / 无限方块 / 无限桶用的辅助计分板
scoreboard objectives add tint_hp dummy
scoreboard objectives add inf_guard dummy
scoreboard objectives add inf_last dummy
# 空投系统临时计分板：统一在 load 创建（空投函数只清数值、不再建板）
scoreboard objectives add drop_info dummy "Drop_Info"
scoreboard players set #objdrop drop_info 1
# 可自定义参数（默认值只在缺失时写入）
function rims:cfg/init
scoreboard objectives add rims_death deathCount "RIMS Deaths"
scoreboard objectives add rims_death_last dummy "RIMS Last Death"
function rims:hud/setup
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
data modify storage rims:kf cause set value "未知"
scoreboard objectives add inf_snow dummy "Inf Snow"
scoreboard objectives add inf_code dummy "Inf Block Code"
scoreboard objectives add rims_px dummy
scoreboard objectives add rims_py dummy
scoreboard objectives add rims_pz dummy
# 伤害数字 / 属性面板
scoreboard objectives add rims_dmg dummy "RIMS Damage"
scoreboard objectives add rims_hp_last dummy "RIMS HP Last"
scoreboard objectives add rims_stats_vals dummy "RIMS Stats"
scoreboard objectives add rims_stats trigger "RIMS Stats Panel"
scoreboard objectives add rims_buff dummy "RIMS Buff"
scoreboard objectives add mushroom_expire dummy "RIMS Mushroom"
scoreboard players set #100 rims_dmg 100
scoreboard players set #10 rims_dmg 10
scoreboard players set #100 rims_stats_vals 100
scoreboard players set #10 rims_stats_vals 10
advancement revoke @a only rims:player/use_tracker
advancement revoke @a only rims:player/use_wanted
advancement revoke @a only rims:player/use_grow_mushroom
advancement revoke @a only rims:player/use_shrink_mushroom
advancement revoke @a only rims:player/mushroom_hurt_player
advancement revoke @a only rims:player/mushroom_attack
