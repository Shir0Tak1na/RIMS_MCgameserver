# 必须以 execute in pit:arena 调用：实物清理作用于场地维度，玩家逻辑用全局选择器。
execute unless score #state pit_state matches 1 run return 0
# 可选的地图逐 tick 逻辑：仅当某张地图把函数登记进 #pit:map/tick 时才会执行（本函数运行在 pit:arena 内）。
function #pit:map/tick
# 玩家断线不会调用 pit:player/exit；只要场内还有其他人，其标签与场地保留，重连后可继续参赛。
# 会话结束或换局时才重连的离线旧身份由 rims:tick 的 pit:session/reap 按 pit_sid 兜底清理。
# 管理员 /function pit:stop 可结束对局；空场由 pit:tick → pit:session/check_empty 自动收尾；/reload 后用 /function pit:resume 恢复计时。
# 死亡计数由原版 deathCount 自动 +1；先给死者挂 pit_dead，等原版重生后 Health>0 的新身体再补发装备。
# 注意：pit_health 是只读的 health 准则，死后仍停在最后生命值，不能用来判断“已经重生”。
execute as @a[tag=pit_player,scores={pit_deaths=1..}] run function pit:player/on_death
execute as @a[tag=pit_player,tag=pit_dead] unless data entity @s {Health:0.0f} run function pit:player/respawn
scoreboard players add #uptime pit_tmp 1
scoreboard players add #hud_t pit_tmp 1
execute if score #hud_t pit_tmp matches 10.. run scoreboard players set #hud_t pit_tmp 0
scoreboard players add #scan_t pit_tmp 1
execute if score #scan_t pit_tmp matches 100.. run scoreboard players set #scan_t pit_tmp 0
# 每 10 tick 清一次掉落物与经验球，防止重开/刷装后堆积；不清箭矢和珍珠。
execute if score #hud_t pit_tmp matches 0 run kill @e[type=minecraft:item,distance=0..]
execute if score #hud_t pit_tmp matches 0 run kill @e[type=minecraft:experience_orb,distance=0..]
execute if score #hud_t pit_tmp matches 0 as @a[tag=pit_player] run function pit:player/hud
