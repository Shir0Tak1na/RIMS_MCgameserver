# 每 tick：队伍人数统计 → 断线宽限 → 判负
# 一队归零后先计时 dc_grace（默认 200t = 10 秒），期间有人回来就清零，避免网络抖动直接判负
# 单人开局（#n <= 1）不判负：以前靠 #solo 标记，标记一旦卡在 1，整段判负会静默失效（两人开局全在一队也不判）
# 注意 #n 只在 start_impl 里写：2 人开局后有人掉线时 #n 仍是 2，宽限与判负照常工作
execute if score #n br_tmp matches ..1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1

execute if score #r br_tmp matches 1.. run scoreboard players set #r0 br_tmp 0
execute if score #b br_tmp matches 1.. run scoreboard players set #b0 br_tmp 0
execute if score #r br_tmp matches 0 run scoreboard players add #r0 br_tmp 1
execute if score #b br_tmp matches 0 run scoreboard players add #b0 br_tmp 1

execute if score #r br_tmp matches 0 if score #b br_tmp matches 1.. if score #r0 br_tmp >= dc_grace br_cfg run function bridge:game/win_blue
execute if score #b br_tmp matches 0 if score #r br_tmp matches 1.. if score #b0 br_tmp >= dc_grace br_cfg run function bridge:game/win_red
execute if score #r br_tmp matches 0 if score #b br_tmp matches 0 if score #r0 br_tmp >= dc_grace br_cfg if score #b0 br_tmp >= dc_grace br_cfg run function bridge:game/draw
