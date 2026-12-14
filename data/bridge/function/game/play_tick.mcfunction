gamerule keep_inventory true
# 复活倒计时
execute as @a[tag=br_respawning] run function bridge:player/respawn_tick

# 记录 Y，掉出场地直接复活
execute as @a[tag=br_alive] store result score @s br_y run data get entity @s Pos[1]
execute as @a[tag=br_alive,scores={br_y=..63}] run function bridge:player/fall_out

# 死亡（PvP / 摔落 / 其它）→ 复活流程
execute as @a[tag=br_alive,scores={br_death=1..}] run function bridge:player/on_death

# 进球判定：蓝队进红洞，红队进蓝洞
execute if score #lock br_tmp matches 0 as @a[tag=br_blue,tag=br_alive,tag=!br_red] at @s if entity @s[x=-853,y=81,z=-295,dx=2,dy=3,dz=2] run function bridge:round/score_blue
execute if score #lock br_tmp matches 0 as @a[tag=br_red,tag=br_alive,tag=!br_blue] at @s if entity @s[x=-853,y=81,z=-217,dx=2,dy=3,dz=2] run function bridge:round/score_red

# 箭矢自动回复：偏差阶梯（目标 3 支，满额 15 秒，每差 1 支 -2 秒）
execute as @a[tag=br_alive] run function bridge:kit/arrow_tick

# 计时
execute if score time_limit br_cfg matches 1.. unless score #overtime br_tmp matches 1 run scoreboard players remove timer br_time 1
execute if score time_limit br_cfg matches 1.. if score timer br_time matches ..0 run function bridge:game/time_up

# UI 每 10 tick 刷新
scoreboard players add #ui br_tmp 1
execute if score #ui br_tmp matches 10.. run function bridge:ui/update
execute if score #ui br_tmp matches 10.. run scoreboard players set #ui br_tmp 0

# 有人退出/某队空
function bridge:game/check_players
