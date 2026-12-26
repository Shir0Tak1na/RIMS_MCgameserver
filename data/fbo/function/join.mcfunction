# 加入候场。只接受主世界里的玩家；对局中不接收新玩家。
function fbo:load
execute unless dimension minecraft:overworld run tellraw @s {"text":"[FBO] 请在主世界候场。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 对局进行中，请等本局结束后再加入。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
execute if entity @s[tag=fbo_pending] run tellraw @s {"text":"[FBO] 你已经在候场名单里了。","color":"gray"}
execute if entity @s[tag=fbo_pending] run return 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
execute if score #pending fbo_tmp >= max_players fbo_cfg run tellraw @s {"text":"[FBO] 候场人数已满。","color":"red"}
execute if score #pending fbo_tmp >= max_players fbo_cfg run return 0
tag @s add fbo_pending
scoreboard players add @s fbo_wins 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已加入 Force Back Others 候场。","color":"green"}]
execute if score #state fbo_state matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已报名，当前共 ","color":"green"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人。","color":"green"}]
execute if score #state fbo_state matches 2 run tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名进行中，时间到后人数达标会自动发车。点击 ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function fbo:leave"},"hover_event":{"action":"show_text","value":"点击退出报名或候场"}}]
execute unless score #state fbo_state matches 2 run tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"尚未开始报名。点击 ","color":"gray"},{"text":"[选择模式并报名]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function fbo:start"},"hover_event":{"action":"show_text","value":"打开 random / to_death / to_top 选择菜单"}},{"text":" 选择 random、to_death 或 to_top，由管理员开启 60 秒报名；退出候场用 /function fbo:leave。","color":"gray"}]
