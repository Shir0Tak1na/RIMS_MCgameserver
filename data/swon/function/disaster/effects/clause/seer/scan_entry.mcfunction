# 宏条目：读 plan.entries[index]，是主刑就揭示并置位
$data modify storage swon:runtime seer.current set from storage swon:runtime plan.entries[$(index)]
execute unless data storage swon:runtime seer.current.name run data modify storage swon:runtime seer.current.name set from storage swon:runtime seer.current.id
execute unless data storage swon:runtime seer.current.name_en run data modify storage swon:runtime seer.current.name_en set from storage swon:runtime seer.current.id
data modify storage swon:runtime seer.current.lvl set value "I"
execute store result score #seer_tier swon_tmp run data get storage swon:runtime seer.current.tier
execute if score #seer_tier swon_tmp matches 2 run data modify storage swon:runtime seer.current.lvl set value "II"
execute if score #seer_tier swon_tmp matches 3.. run data modify storage swon:runtime seer.current.lvl set value "III"
execute if data storage swon:runtime seer.current{cat:"main"} run scoreboard players set #seer_hit swon_tmp 1
execute if data storage swon:runtime seer.current{cat:"main"} as @a[tag=swon_seer] run function swon:disaster/effects/clause/seer/reveal with storage swon:runtime seer.current
