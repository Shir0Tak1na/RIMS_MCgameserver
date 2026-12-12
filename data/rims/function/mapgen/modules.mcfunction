# ============================================================
# 地图模块注册表（MapGen Module Registry）
# ============================================================
# 新增一个地图模块 = 三步，不需要改任何流程函数：
#   1) 结构文件：data/rims/structure/<name>.nbt        → 模板 id = rims:<name>
#                 或 data/minecraft/structure/<name>.nbt → 模板 id = minecraft:<name>
#      占地必须是 48×48（网格间距 48），原点 = 结构最小角（西北下角）
#   2) 在下面追加一行 modules append value 记录（字段见下）
#   3) 需要室内物资点时，新建 data/rims/function/mapgen/indoor/<name>.mcfunction，
#      用 summon 写相对坐标（原点 = 模块原点，y 以模块底面为 0），
#      再在注册行的 indoor 字段填 "rims:mapgen/indoor/<name>"
#
# 字段：
#   id      唯一名，仅用于调试/自检
#   tpl     结构模板 id（必填）
#   y       模块底面 y，即 place template 的 y（必填）
#   w       抽取权重，正整数；概率 = w / 总权重（必填）
#   indoor  室内物资点函数 id（可选；省略 = 该模块没有室内点位）
#   pit     1b = 需要 endfield 式地下开挖（可选；当前只有 endfield）
#
# 抽取顺序 = 本列表顺序；总权重由 rims:mapgen/sum 自动求和，不必手工凑数。
# ============================================================
data modify storage rims:mapgen modules set value []
data modify storage rims:mapgen modules append value {id:"endfield", tpl:"minecraft:endfield", y:98, w:50, indoor:"rims:mapgen/indoor/endfield", pit:1b}
data modify storage rims:mapgen modules append value {id:"volcano", tpl:"minecraft:volcano", y:101, w:50}
data modify storage rims:mapgen modules append value {id:"iceground", tpl:"minecraft:iceground", y:83, w:50, indoor:"rims:mapgen/indoor/iceground"}
data modify storage rims:mapgen modules append value {id:"pond", tpl:"minecraft:pond", y:102, w:125, indoor:"rims:mapgen/indoor/pond"}
data modify storage rims:mapgen modules append value {id:"mountain", tpl:"minecraft:mountain", y:101, w:125, indoor:"rims:mapgen/indoor/mountain"}
data modify storage rims:mapgen modules append value {id:"jungle", tpl:"minecraft:jungle", y:100, w:125, indoor:"rims:mapgen/indoor/jungle"}
data modify storage rims:mapgen modules append value {id:"snowdin", tpl:"minecraft:snowdin", y:102, w:125, indoor:"rims:mapgen/indoor/snowdin"}
data modify storage rims:mapgen modules append value {id:"kindom", tpl:"minecraft:kindom", y:103, w:175, indoor:"rims:mapgen/indoor/kindom"}
data modify storage rims:mapgen modules append value {id:"sand", tpl:"minecraft:sand", y:101, w:175, indoor:"rims:mapgen/indoor/sand"}
data modify storage rims:mapgen modules append value {id:"dragon", tpl:"minecraft:dragon", y:102, w:50}
# 汇总总权重
scoreboard players set #mg_total mapgen 0
data modify storage rims:mapgen sumq set from storage rims:mapgen modules
execute if data storage rims:mapgen sumq[0] run function rims:mapgen/sum
