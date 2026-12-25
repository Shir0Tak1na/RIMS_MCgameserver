# 状态面板：先把队伍人数刷成实时值
# 原来 #r / #b 只在 play_tick → check_players 里写，空闲时显示的是上一局的陈旧数字
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute in bridge:arena run execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute in bridge:arena run execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1
tellraw @s {"text":"──────── 战桥状态 ────────","color":"gold","bold":true}
tellraw @s {"text":"状态：","color":"gray","extra":[{"score":{"name":"state","objective":"br_state"}},{"text":"（0空闲 1准备 2倒计时 3对局 4进球复位 5终局）","color":"gray"}]}
tellraw @s {"text":"比分  红 ","color":"red","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  蓝 ","color":"blue"},{"score":{"name":"蓝队","objective":"br_score"}}]}
tellraw @s {"text":"目标分：","color":"gray","extra":[{"score":{"name":"target_goals","objective":"br_cfg"}},{"text":"    剩余秒：","color":"gray"},{"score":{"name":"#sec","objective":"br_time"}}]}
tellraw @s {"text":"加时：","color":"gray","extra":[{"score":{"name":"#overtime","objective":"br_tmp"}},{"text":"    进球锁定：","color":"gray"},{"score":{"name":"#lock","objective":"br_tmp"}}]}
tellraw @s {"text":"场地就绪：","color":"gray","extra":[{"score":{"name":"#ready","objective":"br_tmp"}},{"text":"    红队在线：","color":"gray"},{"score":{"name":"#r","objective":"br_tmp"}},{"text":"    蓝队在线：","color":"gray"},{"score":{"name":"#b","objective":"br_tmp"}}]}
tellraw @s {"text":"分队：参赛门槛 ","color":"gray","extra":[{"score":{"name":"min_players","objective":"br_cfg"}},{"text":" 人    auto_balance ","color":"gray"},{"score":{"name":"auto_balance","objective":"br_cfg"}},{"text":"（1=拉平 / 0=允许人数不等）    late_join ","color":"gray"},{"score":{"name":"late_join","objective":"br_cfg"}},{"text":"（1=中途补队 / 0=观战）","color":"gray"}]}
function bridge:signup/limits
function rims:signup/status
function rims:plan/status
