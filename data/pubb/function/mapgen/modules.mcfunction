# ============================================================
# 地图模块注册表（MapGen Module Registry）
# ============================================================
# 新增一个地图模块 = 三步，不需要改任何流程函数：
#   1) 结构文件：data/pubb/structure/<name>.nbt → 模板 id = pubb:<name>
#      （2026-12-14 迁移：原先住在 data/minecraft/structure/，id 为 minecraft:<name>；
#        旧副本已归档到 _legacy/minecraft_structure/，别再往 minecraft: 里加地形）
#      占地必须是 48×48（网格间距 48），原点 = 结构最小角（西北下角）
#   2) 在下面追加一行 modules append value 记录（字段见下）
#   3) 需要室内物资点时，新建 data/pubb/function/mapgen/indoor/<name>.mcfunction，
#      用 summon 写相对坐标（原点 = 模块原点，y 以模块底面为 0），
#      再在注册行的 indoor 字段填 "pubb:mapgen/indoor/<name>"
#
# 字段：
#   id      唯一名，仅用于调试/自检
#   tpl     结构模板 id（必填）
#   y       模块底面 y，即 place template 的 y（必填）
#   w       抽取权重，正整数；概率 = w / 总权重（必填）
#   indoor  室内物资点函数 id（可选；省略 = 该模块没有室内点位）
#   pit     1b = 需要 endfield 式地下开挖（可选；当前只有 endfield）
#   dy      Y 偏移（可选，默认 0）：job.y = y + dy + 全局 mg_dy。
#           拼接组（swamp/glacier/desert 2×2、mangrove 2×1）各块内部高度并不相等，
#           要对齐接缝就给每块配 dy，或直接改该块的 y；只用「同组同 y」不成立。
#
# 抽取顺序 = 本列表顺序；总权重由 pubb:mapgen/sum 自动求和，不必手工凑数。
# ============================================================
data modify storage pubb:mapgen modules set value []
# ------------------------------------------------------------
# 基准校准（2026-12-13）：标准地面 = 世界方块 Y = 107
#   陆地 → 可站层最多的那一层放到 107
#   水域 → 开放水域最多的那一层放到 106（标准 −1）
#   山脉 → 山脚层放到 106（标准 −1）
#   2×2 / 2×1 拼接组按整组合并统计取同一个 y，保证零公差可拼
# ------------------------------------------------------------
# endfield：陆地·可站层 9 → 107−9 → y = 98
data modify storage pubb:mapgen modules append value {id:"endfield", tpl:"pubb:endfield", y:98, w:50, indoor:"pubb:mapgen/indoor/endfield", pit:1b}
# volcano：山脉·山脚层 6 → 106−6 → 100，2026-12-13 +2 → y = 102
data modify storage pubb:mapgen modules append value {id:"volcano", tpl:"pubb:volcano", y:102, w:50}
# iceground：陆地·可站层 20 → 107−20 → 87，手动 −3 → 84，2026-12-13 再 +2（地面偏低）→ y = 86
data modify storage pubb:mapgen modules append value {id:"iceground", tpl:"pubb:iceground", y:86, w:50, indoor:"pubb:mapgen/indoor/iceground"}
# pond：陆地·可站层 6 → 107−6 → y = 101
data modify storage pubb:mapgen modules append value {id:"pond", tpl:"pubb:pond", y:101, w:125, indoor:"pubb:mapgen/indoor/pond"}
# mountain：陆地·可站层 9 → 107−9 → 98，手动 +4 → y = 102（山脉 −1 已撤销）
data modify storage pubb:mapgen modules append value {id:"mountain", tpl:"pubb:mountain", y:102, w:125, indoor:"pubb:mapgen/indoor/mountain"}
# jungle：陆地·可站层 5 → 107−5 → y = 102
data modify storage pubb:mapgen modules append value {id:"jungle", tpl:"pubb:jungle", y:102, w:125, indoor:"pubb:mapgen/indoor/jungle"}
# snowdin：陆地·可站层 4 → 107−4 → y = 103
data modify storage pubb:mapgen modules append value {id:"snowdin", tpl:"pubb:snowdin", y:103, w:125, indoor:"pubb:mapgen/indoor/snowdin"}
# kindom：陆地·可站层 3 → 107−3 → y = 104
data modify storage pubb:mapgen modules append value {id:"kindom", tpl:"pubb:kindom", y:104, w:175, indoor:"pubb:mapgen/indoor/kindom"}
# sand：陆地·可站层 4 → 107−4 → 103，手动 −1 → y = 102
data modify storage pubb:mapgen modules append value {id:"sand", tpl:"pubb:sand", y:102, w:175, indoor:"pubb:mapgen/indoor/sand"}
# dragon：陆地·可站层 6 → 107−6 → y = 101
data modify storage pubb:mapgen modules append value {id:"dragon", tpl:"pubb:dragon", y:101, w:25}
# ocean：水域·开放水面层 23 → 106−23 → y = 83
data modify storage pubb:mapgen modules append value {id:"ocean", tpl:"pubb:ocean", y:83, w:63}
# cherry：陆地·可站层 35 → 107−35 → y = 72
data modify storage pubb:mapgen modules append value {id:"cherry", tpl:"pubb:cherry", y:72, w:125}
# spruce：陆地·可站层 21 → 107−21 → y = 86
data modify storage pubb:mapgen modules append value {id:"spruce", tpl:"pubb:spruce", y:86, w:125}
# white：陆地·可站层 33 → 107−33 → y = 74
data modify storage pubb:mapgen modules append value {id:"white", tpl:"pubb:white", y:74, w:75}
# stoneshore1：石岸·山脚层 9（肉眼校准）→ 106−9 → y = 97
data modify storage pubb:mapgen modules append value {id:"stoneshore1", tpl:"pubb:stoneshore1", y:97, w:38}
# mushroom：陆地·可站层 39 → 107−39 → y = 68
data modify storage pubb:mapgen modules append value {id:"mushroom", tpl:"pubb:mushroom", y:68, w:94}
# swampld：【swamp 组】水域·开放水面层 37 → 106−37 → 69，2026-12-13 +1（水面比邻居低）→ y = 70
data modify storage pubb:mapgen modules append value {id:"swampld", tpl:"pubb:swampld", y:70, w:75}
# swamprd：【swamp 组】同上（组内统一） → y = 70
data modify storage pubb:mapgen modules append value {id:"swamprd", tpl:"pubb:swamprd", y:70, w:75}
# swamplu：【swamp 组】同上（组内统一） → y = 70
data modify storage pubb:mapgen modules append value {id:"swamplu", tpl:"pubb:swamplu", y:70, w:75}
# swampru：【swamp 组】同上（组内统一） → y = 70
data modify storage pubb:mapgen modules append value {id:"swampru", tpl:"pubb:swampru", y:70, w:75}
# glacierld：【glacier 组】陆地·可站层 24（冰面）→ 107−24 → y = 83
data modify storage pubb:mapgen modules append value {id:"glacierld", tpl:"pubb:glacierld", y:83, w:31}
# glacierlu：【glacier 组】同上（组内统一） → y = 83
data modify storage pubb:mapgen modules append value {id:"glacierlu", tpl:"pubb:glacierlu", y:83, w:31}
# glacierrd：【glacier 组】同上（组内统一） → y = 83
data modify storage pubb:mapgen modules append value {id:"glacierrd", tpl:"pubb:glacierrd", y:83, w:31}
# glacierru：【glacier 组】同上（组内统一） → y = 83
data modify storage pubb:mapgen modules append value {id:"glacierru", tpl:"pubb:glacierru", y:83, w:31}
# mangrovelt / mangrovert：【mangrove 组】两块是同一水准线截取的，必须共用同一个 y。
# 水面都在结构内 y=27，标准水面 106 → y = 79（陆地 107 / 水面 106，与其它组同高）。
data modify storage pubb:mapgen modules append value {id:"mangrovelt", tpl:"pubb:mangrovelt", y:79, w:31}
# mangrovert：【mangrove 组】同 y = 79（与 mangrovelt 统一，见上）。
data modify storage pubb:mapgen modules append value {id:"mangrovert", tpl:"pubb:mangrovert", y:79, w:31}
# desertld：【desert 组】陆地·可站层 39（合并）→ 107−39 → y = 68
data modify storage pubb:mapgen modules append value {id:"desertld", tpl:"pubb:desertld", y:68, w:88}
# desertlu：【desert 组】同上（组内统一） → y = 68
data modify storage pubb:mapgen modules append value {id:"desertlu", tpl:"pubb:desertlu", y:68, w:88}
# desertrd：【desert 组】同上（组内统一） → y = 68
data modify storage pubb:mapgen modules append value {id:"desertrd", tpl:"pubb:desertrd", y:68, w:88}
# desertru：【desert 组】同上（组内统一） → y = 68
data modify storage pubb:mapgen modules append value {id:"desertru", tpl:"pubb:desertru", y:68, w:88}
# brich：陆地·可站层 33 → 107−33 → y = 74
data modify storage pubb:mapgen modules append value {id:"brich", tpl:"pubb:brich", y:74, w:94}
# 汇总总权重
scoreboard players set #mg_total mapgen 0
data modify storage pubb:mapgen sumq set from storage pubb:mapgen modules
execute if data storage pubb:mapgen sumq[0] run function pubb:mapgen/sum
