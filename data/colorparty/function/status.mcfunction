tellraw @s {"text":"──────── 色盲派对状态 ────────","color":"aqua","bold":true}
tellraw @s {"text":"状态：","color":"gray","extra":[{"score":{"name":"state","objective":"cp_state"}},{"text":"（0空闲 1生成 2倒计时 3回合 4塌陷 5结算 6终局）","color":"gray"}]}
tellraw @s {"text":"回合：","color":"gray","extra":[{"score":{"name":"round","objective":"cp_round"}},{"text":"    存活：","color":"gray"},{"score":{"name":"#alive","objective":"cp_tmp"}},{"text":"    目标色编号：","color":"gray"},{"score":{"name":"#target","objective":"cp_tmp"}}]}
tellraw @s {"text":"倒计时：","color":"gray","extra":[{"score":{"name":"timer","objective":"cp_time"}},{"text":" tick    生成进度：","color":"gray"},{"score":{"name":"#ti","objective":"cp_tmp"}},{"text":" / 400    场地就绪：","color":"gray"},{"score":{"name":"#ready","objective":"cp_tmp"}}]}
function colorparty:signup/limits
function rims:signup/status
function rims:plan/status
