# 以存活玩家为 @s。只补缺失的 FBO 初始装备，不动背包里的箭和其他物品。
# 羊毛：不足一组时清掉该玩家的白色羊毛并补发 64 个可放置羊毛；已有 64 个或更多则不处理。
execute store result score #kit_wool fbo_tmp run clear @s minecraft:white_wool 0
execute if score #kit_wool fbo_tmp matches ..63 run clear @s minecraft:white_wool
execute if score #kit_wool fbo_tmp matches ..63 run loot give @s loot fbo:kit/wool
# 木棍/弓/剪刀：按 fbo_kit 自定义数据只数初始装备；没有就补一件。
execute store result score #kit_stick fbo_tmp run clear @s minecraft:stick[minecraft:custom_data~{fbo_kit:"stick"}] 0
execute if score #kit_stick fbo_tmp matches ..0 run loot give @s loot fbo:kit/stick
execute store result score #kit_bow fbo_tmp run clear @s minecraft:bow[minecraft:custom_data~{fbo_kit:"bow"}] 0
execute if score #kit_bow fbo_tmp matches ..0 run loot give @s loot fbo:kit/bow
# 剪刀：不可破坏且效率 V；只有带 fbo_kit:"shears" 的 FBO 剪刀才算已有，丢了会补。
execute store result score #kit_shears fbo_tmp run clear @s minecraft:shears[minecraft:custom_data~{fbo_kit:"shears"}] 0
execute if score #kit_shears fbo_tmp matches ..0 run loot give @s loot fbo:kit/shears
