tellraw @s {"text":"──────── 战桥 The Bridge ────────","color":"gold","bold":true}
tellraw @s {"text":"[开始报名] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start"},"extra":[{"text":"/function bridge:start（默认60秒报名）","color":"white"}]}
tellraw @s {"text":"[测试开始(1人)] ","color":"aqua","click_event":{"action":"run_command","command":"/function bridge:start/test"},"extra":[{"text":"/function bridge:start/test","color":"white"}]}
tellraw @s {"text":"[报名/候场] ","color":"green","click_event":{"action":"run_command","command":"/function bridge:join"},"extra":[{"text":"/function bridge:join","color":"white"}]}
tellraw @s {"text":"[退出报名] ","color":"yellow","click_event":{"action":"run_command","command":"/function bridge:leave"},"extra":[{"text":"/function bridge:leave","color":"white"}]}
tellraw @s {"text":"[停止] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:stop"},"extra":[{"text":"/function bridge:stop","color":"white"}]}
tellraw @s {"text":"[状态] ","color":"yellow","click_event":{"action":"run_command","command":"/function bridge:status"},"extra":[{"text":"/function bridge:status","color":"white"}]}
tellraw @s {"text":"[预选红队] ","color":"red","click_event":{"action":"run_command","command":"/function bridge:join/red"},"extra":[{"text":"/function bridge:join/red","color":"white"}]}
tellraw @s {"text":"[预选蓝队] ","color":"blue","click_event":{"action":"run_command","command":"/function bridge:join/blue"},"extra":[{"text":"/function bridge:join/blue","color":"white"}]}
tellraw @s {"text":"[清除预选] ","color":"gray","click_event":{"action":"run_command","command":"/function bridge:join/leave"},"extra":[{"text":"/function bridge:join/leave","color":"white"}]}
tellraw @s {"text":"[自定义物品栏] ","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 10"},"extra":[{"text":"/trigger rims_layout_cmd set 10（主世界游戏外拖拽排序）","color":"white","bold":false}]}
tellraw @s {"text":"流程：管理员「开始报名」→ 生存/冒险玩家「报名/候场」→ 倒计时结束后人数达标自动发车；创造/旁观算观众，不能报名，候场后切成创造/旁观会自动退出。中途退出用「退出报名」，预选队标会保留。","color":"gray"}
tellraw @s {"text":"预选：空闲或本局报名/备场期间可点上面按钮预选/换队/自动归队/清除预选；直开准备或对局中不能改。分队：已选队的人保留；没队标的人随机补进人少的那队（奇数就是 2v1 / 3v2 …），最多 100 名候选者。","color":"gray"}
tellraw @s {"text":"配置：target_goals 5 / time_limit 600秒 / respawn_delay 60t / restore_goal 1 / dc_grace 200t","color":"gray"}
tellraw @s {"text":"补充：箭 目标 arrow_max 3 支，满额 15 秒（arrow_base 300t），每离目标差 1 支 -2 秒（arrow_step 40t）","color":"gray"}

tellraw @s {"text":"       min_players 2（1=允许单人开局） / max_players 100 / auto_balance 1（0=允许两队人数不等） / late_join 0（1=场内的未编队玩家自动补队）","color":"gray"}
tellraw @s {"text":"伤害追溯 → /trigger trace_panel set 1（自己的加成）/ set 2（最近一次伤害）；细节见 /function trace:help","color":"aqua"}
tellraw @s {"text":"用 /scoreboard players set <项> br_cfg <值> 修改","color":"dark_gray"}
