# iceground 模板的室内固定物资点（模板局部坐标 → 以模块原点为基准 summon，y 相对模块底面）
# 模板权重 50/1000：权重越低（越稀有）点位数越多，引导玩家去少见地形
# 坐标由 NBT 分析得出：脚下是实心方块、头顶两格净空、上方 14 格内有遮挡（屋顶/树冠）、离边缘 ≥3 格
execute in pubb:arena run summon armor_stand ~13 ~21 ~36 {Tags:["loot_indoor","loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute in pubb:arena run summon armor_stand ~30 ~21 ~34 {Tags:["loot_indoor","loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute in pubb:arena run summon armor_stand ~19 ~21 ~35 {Tags:["loot_indoor","loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
# 追加：提高建筑内物资点密度（硬顶/室内，不选树冠）
execute in pubb:arena run summon armor_stand ~10 ~21 ~26 {Tags:["loot_indoor","loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
execute in pubb:arena run summon armor_stand ~24 ~21 ~35 {Tags:["loot_indoor","loot_point"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
