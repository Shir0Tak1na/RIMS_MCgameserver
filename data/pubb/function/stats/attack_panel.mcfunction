# 伤害加成面板 —— 与 /trigger trace_panel set 1 同一份拆解，直接读 attribute ... modifier value get
# 异色燧石是乘算（add_multiplied_total），所以它单列成百分比，不参与「基础 + 武器 + 锭剑」的加法
tellraw @s {"text":"════════ 伤害加成 ════════","color":"gold","bold":true}
function trace:zero
function trace:side_atk
tellraw @s [{"text":"当前武器 ","color":"gray"},{"nbt":"ctx.weapon","storage":"trace:data","color":"aqua"}]
scoreboard players operation #stat_tmp rims_stats_vals = #eff trace_vals
data modify storage pubb:stats args set value {label:"攻击力合计（有效攻）"}
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #atk trace_vals
data modify storage pubb:stats args.label set value "　属性攻击力（乘算后）"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #bas trace_vals
data modify storage pubb:stats args.label set value "　　基础"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #wep trace_vals
data modify storage pubb:stats args.label set value "　　武器"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #ing trace_vals
data modify storage pubb:stats args.label set value "　　锭剑"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
# 燧石：×10 后走 format（÷100 → i.t），把「百分比×10」还原成 29.0
scoreboard players operation #stat_tmp rims_stats_vals = #flp trace_vals
scoreboard players operation #stat_tmp rims_stats_vals *= #10 rims_stats_vals
data modify storage pubb:stats args.label set value "　　异色燧石（乘算，%）"
function pubb:stats/format
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #str trace_vals
data modify storage pubb:stats args.label set value "　　力量"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
scoreboard players operation #stat_tmp rims_stats_vals = #oth trace_vals
data modify storage pubb:stats args.label set value "　　其他残差"
function pubb:stats/format3
function pubb:stats/line with storage pubb:stats args
tellraw @s {"text":"属性 =（基础 + 武器 + 锭剑）×（1 + 燧石%）；+ 力量 = 合计","color":"dark_gray","italic":true}
tellraw @s {"text":"1 属性 / 2 伤害加成 / trigger trace_panel set 1 看完整追溯","color":"dark_gray","italic":true}
