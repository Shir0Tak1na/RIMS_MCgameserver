execute unless score drop_active rims_drop matches 1 run return 0
# 只有「空投阶段」才允许收尾：比赛已结算/中止时，这条链会把 state 强行改回 4，凭空开出一局（幽灵局）
execute unless score state rims_game matches 3 run return 0
# 把空投期间掉在地上的鞘翅收掉，避免落地后捡回去
execute in pubb:arena run kill @e[type=item,nbt={Item:{id:"minecraft:elytra",components:{"minecraft:custom_data":{pubb_drop_elytra:1b}}}},x=-120,y=60,z=-120,dx=240,dy=260,dz=240]
# 全员落地、或等了 3 分钟还没落地：开始第一阶段。
# 注意这里不强行收鞘翅——还在空中的人继续滑翔，落地时 pubb:drop/tick 会照常调用 land。
scoreboard players set drop_active rims_drop 0
scoreboard players set state rims_game 4
tellraw @a {"text":"[Drop] 空投阶段结束，准备阶段开始。","color":"green","bold":true}
# 还在空中的人：空投阶段的饱和到此结束
execute in pubb:arena run effect clear @a[tag=alive] minecraft:saturation
schedule function pubb:zone/phase_pre 1t
# 全员落地：熄灭物资箱发光（发光只服务于跳伞阶段）
function pubb:loot/glow_end
