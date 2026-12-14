tellraw @s {"text":"──────── 色盲派对 Color Party ────────","color":"aqua","bold":true}
tellraw @s {"text":"[开始] ","color":"aqua","click_event":{"action":"run_command","command":"/function colorparty:start"},"extra":[{"text":"/function colorparty:start","color":"white"}]}
tellraw @s {"text":"[测试开始(1人)] ","color":"aqua","click_event":{"action":"run_command","command":"/function colorparty:start/test"},"extra":[{"text":"/function colorparty:start/test","color":"white"}]}
tellraw @s {"text":"[停止] ","color":"red","click_event":{"action":"run_command","command":"/function colorparty:stop"},"extra":[{"text":"/function colorparty:stop","color":"white"}]}
tellraw @s {"text":"[状态] ","color":"yellow","click_event":{"action":"run_command","command":"/function colorparty:status"},"extra":[{"text":"/function colorparty:status","color":"white"}]}
tellraw @s {"text":"规则：每回合随机目标色，倒计时结束错误颜色消失，站错掉落；等待时间逐回合缩短，最后 1 人获胜。","color":"gray"}
tellraw @s {"text":"配置：wait_start 200t / wait_step 20t / wait_min 60t / fall_delay 40t / fall_buffer 3格 / pvp 0","color":"dark_gray"}
