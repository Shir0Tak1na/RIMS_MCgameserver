tellraw @s {"text":"──────── 战桥 The Bridge ────────","color":"gold","bold":true}
tellraw @s {"text":"[开始] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start"},"extra":[{"text":"/function bridge:start","color":"white"}]}
tellraw @s {"text":"[测试开始(1人)] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start/test"},"extra":[{"text":"/function bridge:start/test","color":"white"}]}
tellraw @s {"text":"[停止] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:stop"},"extra":[{"text":"/function bridge:stop","color":"white"}]}
tellraw @s {"text":"[状态] ","color":"yellow","click_event":{"action":"run_command","command":"/function bridge:status"},"extra":[{"text":"/function bridge:status","color":"white"}]}
tellraw @s {"text":"[加入红队] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:join/red"},"extra":[{"text":"/function bridge:join/red","color":"white"}]}
tellraw @s {"text":"[加入蓝队] ","color":"blue","click_event":{"action":"run_command","command":"/function bridge:join/blue"},"extra":[{"text":"/function bridge:join/blue","color":"white"}]}
tellraw @s {"text":"[离开] ","color":"gray","click_event":{"action":"run_command","command":"/function bridge:join/leave"},"extra":[{"text":"/function bridge:join/leave","color":"white"}]}
tellraw @s {"text":"分队：已选队的人保留；没队标的人随机补进人少的那队（奇数就是 2v1 / 3v2 …），创造 / 旁观算观众","color":"gray"}
tellraw @s {"text":"配置：target_goals 5 / time_limit 600秒 / respawn_delay 60t / restore_goal 1 / dc_grace 200t","color":"gray"}
tellraw @s {"text":"补充：箭 目标 arrow_max 3 支，满额 15 秒（arrow_base 300t），每离目标差 1 支 -2 秒（arrow_step 40t）","color":"gray"}

tellraw @s {"text":"       min_players 2（1=允许单人开局） / auto_balance 1（0=允许两队人数不等） / late_join 0（1=场内的未编队玩家自动补队）","color":"gray"}
tellraw @s {"text":"伤害追溯 → /trigger trace_panel set 1（自己的加成）/ set 2（最近一次伤害）；细节见 /function trace:help","color":"aqua"}
tellraw @s {"text":"用 /scoreboard players set <项> br_cfg <值> 修改","color":"dark_gray"}
