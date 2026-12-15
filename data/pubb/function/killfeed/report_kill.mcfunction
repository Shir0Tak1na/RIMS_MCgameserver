# @s = 死亡玩家：淘汰公示（武器、双方加成、双向伤害、推演）全部由通用层 trace:kill 出；PUBB 只提供适配层的播报
# 击杀者的武器名 / 攻击力拆解由 trace 实时读，不再依赖 kf_last / kf_dmg 那套 ×10 的旧计数
# 告诉通用层击杀者是谁（#killer = 击杀者的 trace_id，0 = 没查到）
scoreboard players set #killer trace_vals 0
execute if entity @a[tag=kf_killer] run scoreboard players operation #killer trace_vals = @a[tag=kf_killer,limit=1] trace_id
function trace:kill
