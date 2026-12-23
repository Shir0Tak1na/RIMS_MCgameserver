# 单条预告（聊天框）：先备好 fc.name/name_en/lvl，再交给绑定 fc 的宏函数输出
$data modify storage swon:runtime fc set from storage swon:runtime plan.entries[$(index)]
execute unless data storage swon:runtime fc.name run data modify storage swon:runtime fc.name set from storage swon:runtime fc.id
execute unless data storage swon:runtime fc.name_en run data modify storage swon:runtime fc.name_en set from storage swon:runtime fc.id
execute store result score #fc_tier swon_tmp run data get storage swon:runtime fc.tier
data modify storage swon:runtime fc.lvl set value "I"
execute if score #fc_tier swon_tmp matches 2 run data modify storage swon:runtime fc.lvl set value "II"
execute if score #fc_tier swon_tmp matches 3.. run data modify storage swon:runtime fc.lvl set value "III"
function swon:disaster/phase/forecast_show with storage swon:runtime fc
