# 必须以 execute in pit:arena 调用：实物清理作用于场地维度，玩家逻辑用全局选择器。
execute unless score #state pit_state matches 1 run return 0
# 可选的地图逐 tick 逻辑：仅当某张地图把函数登记进 #pit:map/tick 时才会执行（本函数运行在 pit:arena 内）。
function #pit:map/tick
# 玩家断线不会调用 pit:player/exit；只要场内还有其他人，其标签与场地保留，重连后可继续参赛。
# 管理员 /function pit:stop 可结束对局；空场由 pit:tick → pit:session/check_empty 自动收尾；/reload 后用 /function pit:resume 恢复计时。
# 死亡计数由原版 deathCount 自动 +1；先处理死亡，再处理已复活且生命恢复的玩家。
execute as @a[tag=pit_player,scores={pit_deaths=1..}] run function pit:player/on_death
execute as @a[tag=pit_player,tag=pit_dead,scores={pit_health=1..}] run function pit:player/respawn
scoreboard players add #uptime pit_tmp 1
scoreboard players add #hud_t pit_tmp 1
execute if score #hud_t pit_tmp matches 10.. run scoreboard players set #hud_t pit_tmp 0
scoreboard players add #scan_t pit_tmp 1
execute if score #scan_t pit_tmp matches 100.. run scoreboard players set #scan_t pit_tmp 0
# 每 10 tick 清一次掉落物与经验球，防止重开/刷装后堆积；不清箭矢和珍珠。
execute if score #hud_t pit_tmp matches 0 run kill @e[type=minecraft:item,distance=0..]
execute if score #hud_t pit_tmp matches 0 run kill @e[type=minecraft:experience_orb,distance=0..]
execute if score #hud_t pit_tmp matches 0 as @a[tag=pit_player] run function pit:player/hud
# 每 0.5 秒检查一次：珍珠、指令或其他方式把存活玩家带出围墙或当前地图允许的高度时，按该图 spawn 拉回。
execute if score #hud_t pit_tmp matches 0 if data storage pit:map active run function pit:map/check_bounds with storage pit:map active
