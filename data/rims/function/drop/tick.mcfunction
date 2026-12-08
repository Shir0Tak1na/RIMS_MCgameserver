# 每 tick：起飞倒计时 → 落地检测 → 超时兜底
# 倒计时用计分板而不是 schedule：schedule 可能被清场/重开误清，计分板不会
execute if score drop_wait rims_drop matches 1.. run scoreboard players remove drop_wait rims_drop 1
execute if score drop_wait rims_drop matches 0 run function rims:drop/launch
execute if score drop_wait rims_drop matches 0 run scoreboard players set drop_wait rims_drop -1

execute if entity @a[tag=skydiving] run scoreboard players remove drop_timer rims_drop 1
execute if score drop_grace rims_drop matches 1.. run scoreboard players remove drop_grace rims_drop 1
execute as @a[tag=skydiving] run function rims:drop/parachute
execute as @a[tag=skydiving,nbt={OnGround:1b}] run function rims:drop/land
# 只有“正在进行中的空投”才允许结算，避免超时后每 tick 重复 end
execute if score drop_active rims_drop matches 1 if entity @a[tag=skydiving] if score drop_timer rims_drop matches ..0 run function rims:drop/end
execute if score drop_active rims_drop matches 1 unless entity @a[tag=skydiving] run function rims:drop/end
