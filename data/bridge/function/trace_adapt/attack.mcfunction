# @s = 攻击者（minecraft:player_hurt_entity 成就奖励）
advancement revoke @s only bridge:trace/attack
# 只在战桥场地里归因：同一份成就在全场玩家身上都会触发，别去插手大逃杀的账
execute if dimension bridge:arena run scoreboard players operation #att trace_vals = @s trace_id
# 受害者 = 最近一个「刚挨打」的人：trace:hurt 会给受害者置 trace_win=2，正好是 2 tick 的受伤窗口
execute if dimension bridge:arena run execute at @s as @a[scores={trace_win=1..},limit=1,sort=nearest,distance=0..] unless score @s trace_id = #att trace_vals run scoreboard players operation @s trace_att = #att trace_vals
