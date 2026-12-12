tellraw @s {"text":"──────── 战桥状态 ────────","color":"gold","bold":true}
tellraw @s {"text":"状态：","color":"gray","extra":[{"score":{"name":"state","objective":"br_state"}},{"text":"（0空闲 1准备 2倒计时 3对局 4进球复位 5终局）","color":"gray"}]}
tellraw @s {"text":"比分  红 ","color":"red","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  蓝 ","color":"blue"},{"score":{"name":"蓝队","objective":"br_score"}}]}
tellraw @s {"text":"目标分：","color":"gray","extra":[{"score":{"name":"target_goals","objective":"br_cfg"}},{"text":"    剩余秒：","color":"gray"},{"score":{"name":"#sec","objective":"br_time"}}]}
tellraw @s {"text":"加时：","color":"gray","extra":[{"score":{"name":"#overtime","objective":"br_tmp"}},{"text":"    进球锁定：","color":"gray"},{"score":{"name":"#lock","objective":"br_tmp"}}]}
tellraw @s {"text":"场地就绪：","color":"gray","extra":[{"score":{"name":"#ready","objective":"br_tmp"}},{"text":"    红队在线：","color":"gray"},{"score":{"name":"#r","objective":"br_tmp"}},{"text":"    蓝队在线：","color":"gray"},{"score":{"name":"#b","objective":"br_tmp"}}]}
