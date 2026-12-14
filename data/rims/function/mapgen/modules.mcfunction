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
# ------------------------------------------------------------
# 基准校准（2026-12-13）：标准地面 = 世界方块 Y = 107
#   陆地 → 可站层最多的那一层放到 107
#   水域 → 开放水域最多的那一层放到 106（标准 −1）
#   山脉 → 山脚层放到 106（标准 −1）
#   2×2 / 2×1 拼接组按整组合并统计取同一个 y，保证零公差可拼
# ------------------------------------------------------------
# endfield：陆地·可站层 9 → 107−9 → y = 98
data modify storage rims:mapgen modules append value {id:"endfield", tpl:"minecraft:endfield", y:98, w:50, indoor:"rims:mapgen/indoor/endfield", pit:1b}
# volcano：山脉·山脚层 6 → 106−6 → 100，2026-12-13 +2 → y = 102
data modify storage rims:mapgen modules append value {id:"volcano", tpl:"minecraft:volcano", y:102, w:50}
# iceground：陆地·可站层 20 → 107−20 → 87，手动 −3 → 84，2026-12-13 再 +2（地面偏低）→ y = 86
data modify storage rims:mapgen modules append value {id:"iceground", tpl:"minecraft:iceground", y:86, w:50, indoor:"rims:mapgen/indoor/iceground"}
# pond：陆地·可站层 6 → 107−6 → y = 101
data modify storage rims:mapgen modules append value {id:"pond", tpl:"minecraft:pond", y:101, w:125, indoor:"rims:mapgen/indoor/pond"}
# mountain：陆地·可站层 9 → 107−9 → 98，手动 +4 → y = 102（山脉 −1 已撤销）
data modify storage rims:mapgen modules append value {id:"mountain", tpl:"minecraft:mountain", y:102, w:125, indoor:"rims:mapgen/indoor/mountain"}
# jungle：陆地·可站层 5 → 107−5 → y = 102
data modify storage rims:mapgen modules append value {id:"jungle", tpl:"minecraft:jungle", y:102, w:125, indoor:"rims:mapgen/indoor/jungle"}
# snowdin：陆地·可站层 4 → 107−4 → y = 103
data modify storage rims:mapgen modules append value {id:"snowdin", tpl:"minecraft:snowdin", y:103, w:125, indoor:"rims:mapgen/indoor/snowdin"}
# kindom：陆地·可站层 3 → 107−3 → y = 104
data modify storage rims:mapgen modules append value {id:"kindom", tpl:"minecraft:kindom", y:104, w:175, indoor:"rims:mapgen/indoor/kindom"}
# sand：陆地·可站层 4 → 107−4 → 103，手动 −1 → y = 102
data modify storage rims:mapgen modules append value {id:"sand", tpl:"minecraft:sand", y:102, w:175, indoor:"rims:mapgen/indoor/sand"}
# dragon：陆地·可站层 6 → 107−6 → y = 101
data modify storage rims:mapgen modules append value {id:"dragon", tpl:"minecraft:dragon", y:101, w:25}
# ocean：水域·开放水面层 23 → 106−23 → y = 83
data modify storage rims:mapgen modules append value {id:"ocean", tpl:"minecraft:ocean", y:83, w:63}
# cherry：陆地·可站层 35 → 107−35 → y = 72
data modify storage rims:mapgen modules append value {id:"cherry", tpl:"minecraft:cherry", y:72, w:125}
# spruce：陆地·可站层 21 → 107−21 → y = 86
data modify storage rims:mapgen modules append value {id:"spruce", tpl:"minecraft:spruce", y:86, w:125}
# white：陆地·可站层 33 → 107−33 → y = 74
data modify storage rims:mapgen modules append value {id:"white", tpl:"minecraft:white", y:74, w:75}
# stoneshore1：石岸·山脚层 9（肉眼校准）→ 106−9 → y = 97
data modify storage rims:mapgen modules append value {id:"stoneshore1", tpl:"minecraft:stoneshore1", y:97, w:38}
# mushroom：陆地·可站层 39 → 107−39 → y = 68
data modify storage rims:mapgen modules append value {id:"mushroom", tpl:"minecraft:mushroom", y:68, w:94}
# swampld：【swamp 组】水域·开放水面层 37 → 106−37 → 69，2026-12-13 +1（水面比邻居低）→ y = 70
data modify storage rims:mapgen modules append value {id:"swampld", tpl:"minecraft:swampld", y:70, w:75}
# swamprd：【swamp 组】同上（组内统一） → y = 70
data modify storage rims:mapgen modules append value {id:"swamprd", tpl:"minecraft:swamprd", y:70, w:75}
# swamplu：【swamp 组】同上（组内统一） → y = 70
data modify storage rims:mapgen modules append value {id:"swamplu", tpl:"minecraft:swamplu", y:70, w:75}
# swampru：【swamp 组】同上（组内统一） → y = 70
data modify storage rims:mapgen modules append value {id:"swampru", tpl:"minecraft:swampru", y:70, w:75}
# glacierld：【glacier 组】陆地·可站层 24（冰面）→ 107−24 → y = 83
data modify storage rims:mapgen modules append value {id:"glacierld", tpl:"minecraft:glacierld", y:83, w:31}
# glacierlu：【glacier 组】同上（组内统一） → y = 83
data modify storage rims:mapgen modules append value {id:"glacierlu", tpl:"minecraft:glacierlu", y:83, w:31}
# glacierrd：【glacier 组】同上（组内统一） → y = 83
data modify storage rims:mapgen modules append value {id:"glacierrd", tpl:"minecraft:glacierrd", y:83, w:31}
# glacierru：【glacier 组】同上（组内统一） → y = 83
data modify storage rims:mapgen modules append value {id:"glacierru", tpl:"minecraft:glacierru", y:83, w:31}
# mangrovelt：【mangrove 组】陆地·可站层 28 → 107−28（水顶层 27 同解） → 79，2026-12-13 −5（整体偏高）→ y = 74
data modify storage rims:mapgen modules append value {id:"mangrovelt", tpl:"minecraft:mangrovelt", y:74, w:31}
# mangrovert：【mangrove 组】同上（组内统一） → y = 74
data modify storage rims:mapgen modules append value {id:"mangrovert", tpl:"minecraft:mangrovert", y:74, w:31}
# desertld：【desert 组】陆地·可站层 39（合并）→ 107−39 → y = 68
data modify storage rims:mapgen modules append value {id:"desertld", tpl:"minecraft:desertld", y:68, w:88}
# desertlu：【desert 组】同上（组内统一） → y = 68
data modify storage rims:mapgen modules append value {id:"desertlu", tpl:"minecraft:desertlu", y:68, w:88}
# desertrd：【desert 组】同上（组内统一） → y = 68
data modify storage rims:mapgen modules append value {id:"desertrd", tpl:"minecraft:desertrd", y:68, w:88}
# desertru：【desert 组】同上（组内统一） → y = 68
data modify storage rims:mapgen modules append value {id:"desertru", tpl:"minecraft:desertru", y:68, w:88}
# brich：陆地·可站层 33 → 107−33 → y = 74
data modify storage rims:mapgen modules append value {id:"brich", tpl:"minecraft:brich", y:74, w:94}
# 汇总总权重
scoreboard players set #mg_total mapgen 0
data modify storage rims:mapgen sumq set from storage rims:mapgen modules
execute if data storage rims:mapgen sumq[0] run function rims:mapgen/sum