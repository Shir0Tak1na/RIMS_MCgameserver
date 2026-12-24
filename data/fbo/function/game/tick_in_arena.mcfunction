# 只在 fbo:arena 里执行。先测高度，与当前地图的 #fall_y 淘汰线比较，再按模式处理，最后判终局。
execute unless score #state fbo_state matches 1 run return 0
# FBO 不用末影螨机制：末影珍珠落地产生后会立刻清除，避免留下末影螨或误伤玩家。
kill @e[type=minecraft:endermite]
execute as @a[tag=fbo_alive] run function fbo:player/probe_height
execute if score #mode fbo_tmp matches 0 as @a[tag=fbo_alive] if score @s fbo_py <= #fall_y fbo_tmp run function fbo:player/eliminate
execute if score #mode fbo_tmp matches 1 as @a[tag=fbo_alive] if score @s fbo_py <= #fall_y fbo_tmp run function fbo:mode/fall_top
function fbo:event/tick
function fbo:kit/tick
function fbo:blocks/tick
scoreboard players add #elapsed fbo_tmp 1
execute if score #mode fbo_tmp matches 1 run function fbo:mode/tick
execute store result score #alive fbo_tmp run execute if entity @a[tag=fbo_alive]
execute store result score #participants fbo_tmp run execute if entity @a[tag=fbo_participant]
# 管理员调试 to_death：固定 10 秒（200 tick）到点结算，由 finish_to_death 判定调用者获胜；到点前持续调度。
execute if score #debug fbo_tmp matches 1 if score #mode fbo_tmp matches 0 if score #elapsed fbo_tmp matches ..199 run schedule function fbo:game/tick 1t
execute if score #debug fbo_tmp matches 1 if score #mode fbo_tmp matches 0 if score #elapsed fbo_tmp matches 200.. run function fbo:game/finish
# 正常 to_death：两人及以上参赛剩 1 人存活终局；单人局存活 1 人继续，掉台（存活 0）才结算。
execute if score #debug fbo_tmp matches 0 if score #mode fbo_tmp matches 0 if score #alive fbo_tmp matches 2.. run schedule function fbo:game/tick 1t
execute if score #debug fbo_tmp matches 0 if score #mode fbo_tmp matches 0 if score #alive fbo_tmp matches 1 if score #participants fbo_tmp matches 1 run schedule function fbo:game/tick 1t
execute if score #debug fbo_tmp matches 0 if score #mode fbo_tmp matches 0 if score #alive fbo_tmp matches 0 run function fbo:game/finish
execute if score #debug fbo_tmp matches 0 if score #mode fbo_tmp matches 0 if score #alive fbo_tmp matches 1 if score #participants fbo_tmp matches 2.. run function fbo:game/finish
# to_top：不断复活，只有倒计时结束才结算；存活人数不影响倒计时。
execute if score #mode fbo_tmp matches 1 if score #elapsed fbo_tmp < #top_total fbo_tmp run schedule function fbo:game/tick 1t
execute if score #mode fbo_tmp matches 1 if score #elapsed fbo_tmp >= #top_total fbo_tmp run function fbo:game/finish
