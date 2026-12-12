tellraw @s {"text":"──────── 战桥 The Bridge ────────","color":"gold","bold":true}
tellraw @s {"text":"[开始] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start"},"extra":[{"text":"/function bridge:start","color":"white"}]}
tellraw @s {"text":"[测试开始(1人)] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start/test"},"extra":[{"text":"/function bridge:start/test","color":"white"}]}
tellraw @s {"text":"[停止] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:stop"},"extra":[{"text":"/function bridge:stop","color":"white"}]}
tellraw @s {"text":"[状态] ","color":"yellow","click_event":{"action":"run_command","command":"/function bridge:status"},"extra":[{"text":"/function bridge:status","color":"white"}]}
tellraw @s {"text":"[加入红队] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:join/red"},"extra":[{"text":"/function bridge:join/red","color":"white"}]}
tellraw @s {"text":"[加入蓝队] ","color":"blue","click_event":{"action":"run_command","command":"/function bridge:join/blue"},"extra":[{"text":"/function bridge:join/blue","color":"white"}]}
tellraw @s {"text":"[离开] ","color":"gray","click_event":{"action":"run_command","command":"/function bridge:join/leave"},"extra":[{"text":"/function bridge:join/leave","color":"white"}]}
tellraw @s {"text":"配置：target_goals 5 / time_limit 600秒 / respawn_delay 60t / restore_goal 1 / arrow_regen 70t","color":"gray"}
tellraw @s {"text":"用 /scoreboard players set <项> br_cfg <值> 修改","color":"dark_gray"}
