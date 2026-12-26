tellraw @s {"text":"──────── 色盲派对 Color Party ────────","color":"aqua","bold":true}
tellraw @s {"text":"[开始报名] ","color":"aqua","click_event":{"action":"run_command","command":"/function colorparty:start"},"extra":[{"text":"/function colorparty:start（默认60秒报名）","color":"white"}]}
tellraw @s {"text":"[测试开始(1人)] ","color":"aqua","click_event":{"action":"run_command","command":"/function colorparty:start/test"},"extra":[{"text":"/function colorparty:start/test","color":"white"}]}
tellraw @s {"text":"[报名/候场] ","color":"green","click_event":{"action":"run_command","command":"/function colorparty:join"},"extra":[{"text":"/function colorparty:join","color":"white"}]}
tellraw @s {"text":"[退出报名] ","color":"yellow","click_event":{"action":"run_command","command":"/function colorparty:leave"},"extra":[{"text":"/function colorparty:leave","color":"white"}]}
tellraw @s {"text":"[停止] ","color":"red","click_event":{"action":"run_command","command":"/function colorparty:stop"},"extra":[{"text":"/function colorparty:stop","color":"white"}]}
tellraw @s {"text":"[状态] ","color":"yellow","click_event":{"action":"run_command","command":"/function colorparty:status"},"extra":[{"text":"/function colorparty:status","color":"white"}]}
tellraw @s {"text":"规则：每回合重铺棋盘，随机目标色（16 色 × 混凝土/陶瓦，共 32 类）；倒计时结束其它颜色消失，站错掉落。回合越靠后，同色连片越小。","color":"gray"}
tellraw @s {"text":"配置：wait_start 200t / wait_step 20t / wait_min 60t / fall_delay 40t / fall_buffer 3格 / clump_start 4格 / pvp 0","color":"dark_gray"}
tellraw @s {"text":"报名：管理员「开始报名」→ 生存/冒险玩家「报名/候场」→ 场地就绪后倒计时；人数达到 min_players 且不超过 max_players 才发车（默认 60 秒、2～100 人）。创造/旁观算观众，不能报名；候场后切成创造/旁观会自动退出，不占名额也不被拉入场。","color":"gray"}
