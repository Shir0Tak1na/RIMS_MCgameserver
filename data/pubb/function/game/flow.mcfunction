# 每 tick 的对局看门狗：状态一变就把计时清零，卡死时只提醒不强制
execute unless score state rims_game = last rims_game run scoreboard players set timer rims_game 0
scoreboard players operation last rims_game = state rims_game
scoreboard players add timer rims_game 1

# 卡住提醒：只在越过阈值的那一 tick 播一次，不刷屏
execute if score timer rims_game matches 200 if score state rims_game matches 1 run tellraw @a {"text":"[Game] 清场超过 10 秒：用 /function pubb:game/status 看状态","color":"red"}
execute if score timer rims_game matches 1800 if score state rims_game matches 2 run tellraw @a {"text":"[Game] 建图超过 90 秒，可能卡住","color":"red"}
execute if score timer rims_game matches 4800 if score state rims_game matches 3 run tellraw @a {"text":"[Game] 空投超过 4 分钟，3 分钟兜底可能失效","color":"red"}
execute if score timer rims_game matches 12000 if score state rims_game matches 4 run tellraw @a {"text":"[Game] 对局超过 10 分钟，schedule 链可能丢了","color":"red"}

# ===== 开场保险 =====
# 状态 2（建图中）且地图已就绪：不管大厅倒计时那条链有没有断，直接入场
# 计划管理器接管后，正常入场由 rims:plan/enter 负责；这里只在「没有计划在跑」时兜底，
# 否则倒计时还没走完就被这一行抢跑（旧版靠 lobby_time 区分，现在看 plan_phase）
execute if score plan_phase rims_plan matches 0 if score state rims_game matches 2 if score mg_autostart mapgen matches 0 if score #map_ready rims_game matches 1 if score lobby_time rims_game matches ..0 run function pubb:game/lobby_go

# ===== 空投保险 =====
# 状态 3（该空投了）但 drop_active 还是 0：说明 launch 没被排上，5 秒后重排一次
execute if score state rims_game matches 3 if score cfg_drop rims_cfg matches 1 if score drop_active rims_drop matches 0 if score timer rims_game matches 100 run function pubb:drop/start
execute if score state rims_game matches 3 if score cfg_drop rims_cfg matches 1 if score drop_active rims_drop matches 0 if score timer rims_game matches 100 run tellraw @a {"text":"[Game] 空投未触发，已重新排程。","color":"yellow"}

# ===== 存活 / 胜负 =====
# 重生点跟着玩家走：doImmediateRespawn 开启后死亡瞬间原地复活，再由 eliminate 切成旁观
execute if score state rims_game matches 4..7 as @a[tag=alive] at @s run spawnpoint @s ~ ~ ~
# 对局中途在 pubb:arena 里补登记的参赛者（如观众切回生存）：补登记为参赛者，否则他会「打不死也不计入胜负」
# 只认生存 / 冒险（两条筛选，避免同一选择器里写两遍 gamemode=）；创造 / 旁观是观众，不登记
# 必须 at @s if dimension pubb:arena：@a 无空间参数是全服选择器，不加维度条件会把主世界新加入的生存玩家
#   也登记成 alive（人在场外、计数在场上，直接破坏存活 / 胜负 / DRAW 判定）
execute in pubb:arena run execute if score state rims_game matches 4..5 as @a[tag=!alive,tag=!eliminated,gamemode=survival] at @s if dimension pubb:arena run function pubb:game/join_match
execute in pubb:arena run execute if score state rims_game matches 4..5 as @a[tag=!alive,tag=!eliminated,gamemode=adventure] at @s if dimension pubb:arena run function pubb:game/join_match
execute in pubb:arena run execute if score state rims_game matches 7 as @a[tag=!alive,tag=!eliminated,gamemode=survival] at @s if dimension pubb:arena run function pubb:game/join_match
execute in pubb:arena run execute if score state rims_game matches 7 as @a[tag=!alive,tag=!eliminated,gamemode=adventure] at @s if dimension pubb:arena run function pubb:game/join_match

# 伤害追溯的追踪名单跟着 alive 走：进对局就标上，淘汰/结算就摘掉（自愈，漏标也没关系）
execute as @a[tag=alive,tag=!trace_on] run tag @s add trace_on
execute as @a[tag=trace_on,tag=!alive] run tag @s remove trace_on

# 锭刀：按背包里对应锭的数量维护攻击力加成（0.5/个）
execute as @a run function pubb:ingot_sword/tick

# 异色材料：按背包里的数量维护属性加成
execute as @a run function pubb:tint/tick

# 无限桶：用掉后由 advancement 记录类型，pubb:infinite/tick 把空桶换回
execute as @a run function pubb:infinite/tick

# 被淘汰的人复活后可能不是旁观（重生会读实体上的 gamemode），这里每 tick 兜一次
execute in pubb:arena run execute if score state rims_game matches 1..7 as @a[tag=eliminated,gamemode=!spectator] run gamemode spectator @s
execute if score state rims_game matches 3..5 run function pubb:game/check
execute if score state rims_game matches 7 run function pubb:game/check
# 大厅/建图阶段统一冒险模式，防止破坏地图；跳伞起飞时由 pubb:drop/launch 切回生存
# mode1 报名/备场时不能在这里按全服模式抓人：正常入场只由 plan/admit_player 转换报名者。
# mode2 直开保留旧行为：只把「生存」转成冒险；创造 / 旁观是观众，不被拉过来
execute unless score plan_mode rims_plan matches 1 in pubb:arena run execute if score state rims_game matches 1..2 as @a[gamemode=survival] run gamemode adventure @s
# 一次性 RPG：打空后发射火球并消耗本体（同时兜底 shot 成就未触发）
execute as @a if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust",state:1}] unless data entity @s SelectedItem.components."minecraft:charged_projectiles"[0] run function pubb:item/panzerfaust/rpg_fire_main
execute as @a if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust",state:1}] unless items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust"}] unless data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[0] run function pubb:item/panzerfaust/rpg_fire_off
# 击杀信息：血量/伤害追踪
execute as @a run function pubb:killfeed/tick
# 记录存活玩家上一 tick 的坐标：尸体箱用它定位死亡点（doImmediateRespawn 会立刻把玩家送回重生点）
execute in pubb:arena run execute as @a[tag=alive] store result score @s rims_px run data get entity @s Pos[0]
execute in pubb:arena run execute as @a[tag=alive] store result score @s rims_py run data get entity @s Pos[1]
execute in pubb:arena run execute as @a[tag=alive] store result score @s rims_pz run data get entity @s Pos[2]
# 诸葛连弩：不自动上膛。弹匣打空后由玩家自己按住右键上膛（原版动作，消耗 1 支箭），
# 打出手拉上膛那一发时才按背包箭矢补满弹匣；下面两个挂点目前是空实现，留着方便以后调整
execute as @a if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function pubb:item/repeater_crossbow/charge_main
execute as @a if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function pubb:item/repeater_crossbow/charge_off
