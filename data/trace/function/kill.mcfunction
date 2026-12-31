# @s = 死者；#killer = 击杀者的 trace_id（玩法在调用前写入，0 = 没查到）
# 击方按此刻的装备/状态现算，受害者按此刻的防御现算 —— 与致死一击相隔不到一秒，实时值最准
function trace:zero
scoreboard players operation #pb trace_vals = @s trace_id
scoreboard players operation #pa trace_vals = #killer trace_vals
scoreboard players operation #byp trace_vals = @s trace_byp
execute if score #pa trace_vals matches 1.. as @a if score @s trace_id = #pa trace_vals run function trace:side_atk
function trace:side_def
# 致死一击 = 最近结算的那一下（命中记录跑在死亡判定之前，致死那一击拿得到）
scoreboard players operation #kdm trace_vals = @s trace_last
scoreboard players operation #kdm trace_vals *= #c10 trace_vals
scoreboard players operation #dmg1k trace_vals = #kdm trace_vals
scoreboard players operation #dmg trace_vals = #kdm trace_vals
function trace:calc
# 环境死亡（无击杀者）同样按受害者的抗性/穿透折算，与 hit 的环境分支保持一致口径。
scoreboard players set #envr trace_vals 0
execute if score #pa trace_vals matches 0 if score #reslv trace_vals matches 1.. unless score #byp trace_vals matches 1 run scoreboard players set #envr trace_vals 1
execute if score #pa trace_vals matches 0 run scoreboard players operation #exp trace_vals = #dmg1k trace_vals
execute if score #pa trace_vals matches 0 run scoreboard players set #pct trace_vals 1000
execute if score #envr trace_vals matches 1 run function trace:env_calc
# 交锋：谁打谁多少，两边各记各的，不互相推断；只有「当前对手确实是对方」才认这对数
execute if score #pa trace_vals matches 1.. as @a if score @s trace_id = #pa trace_vals run scoreboard players operation #out trace_vals = @s trace_out
scoreboard players operation #out trace_vals *= #c10 trace_vals
execute if score #pa trace_vals matches 1.. as @a if score @s trace_id = #pa trace_vals run scoreboard players operation #nin trace_vals = @s trace_in
scoreboard players operation #nin trace_vals *= #c10 trace_vals
execute if score @s trace_opp = #pa trace_vals run scoreboard players operation #a2b trace_vals = @s trace_oo
scoreboard players operation #a2b trace_vals *= #c10 trace_vals
execute if score @s trace_opp = #pa trace_vals run scoreboard players operation #a2bn trace_vals = @s trace_oh
execute if score #pa trace_vals matches 1.. as @a if score @s trace_id = #pa trace_vals if score @s trace_opp = #pb trace_vals run scoreboard players operation #b2a trace_vals = @s trace_oo
scoreboard players operation #b2a trace_vals *= #c10 trace_vals
execute if score #pa trace_vals matches 1.. as @a if score @s trace_id = #pa trace_vals if score @s trace_opp = #pb trace_vals run scoreboard players operation #b2an trace_vals = @s trace_oh
# 出块：玩法配了 hook_kill 就用它的播报，否则用通用块
data modify storage trace:data b set value {p:"k"}
function trace:build with storage trace:data b
# 钩子 id 并进 k：这样玩法播报既能拿 $(f) 被 call_hook 调到，也能拿 $(wp) 这些参数
data remove storage trace:data k.f
data modify storage trace:data k.f set from storage trace:data cfg.hook_kill
# 上面先 remove：cfg 里没有钩子时 set from 会失败并留下上一次的旧值（会跑 PUBB 的公示/飘字）
# 有钩子就交给玩法播报；没有钩子时按「有没有击杀者」分成两种通用块
execute if data storage trace:data k.f run function trace:call_hook_k with storage trace:data k
execute unless data storage trace:data k.f if score #pa trace_vals matches 1.. run function trace:msg_kill with storage trace:data k
# 没有击杀者（灾害 / 环境死亡）不能走「被 X 淘汰」：选择器匹配不到人，攻击侧数值也全是 0
execute unless data storage trace:data k.f if score #pa trace_vals matches ..0 run function trace:msg_kill_env with storage trace:data k
