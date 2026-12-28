# 主索引：三条常用命令 + 子页入口
tellraw @s {"text":"══════════ R.I.M.S. 命令索引 ══════════","color":"#95ffe9","bold":true}
tellraw @s {"text":"▸ /function pubb:start    开启报名（默认60秒，人数达标自动发车）","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function pubb:start"}}
tellraw @s {"text":"▸ /function pubb:join     加入报名/候场（点击按钮也可报名）","color":"green","click_event":{"action":"run_command","command":"/function pubb:join"}}
tellraw @s {"text":"▸ /function pubb:leave    退出报名/候场","color":"green","click_event":{"action":"run_command","command":"/function pubb:leave"}}
tellraw @s {"text":"▸ /function pubb:status   看现在跑到哪一步","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function pubb:status"}}
tellraw @s {"text":"▸ /function pubb:stop     中途停掉并归位","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function pubb:stop"}}
tellraw @s {"text":"▸ /function pubb:diag     详细诊断","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function pubb:diag"}}
tellraw @s {"text":"▸ /function pubb:cfg      游戏内调参（可点击）","color":"aqua","click_event":{"action":"copy_to_clipboard","value":"/function pubb:cfg"}}
tellraw @s {"text":"▸ 属性面板 → /trigger rims_stats set 1；伤害加成 → set 2","color":"aqua"}
tellraw @s {"text":"▸ 伤害追溯 → /trigger trace_panel set 1（自己的加成）/ set 2（最近一次伤害）","color":"aqua"}
tellraw @s {"text":" "}
tellraw @s {"text":"▸ [2] 安全区 / 缩圈   → /trigger rims_help set 2","color":"yellow"}
tellraw @s {"text":"▸ [3] 空投 / 物资     → /trigger rims_help set 3","color":"yellow"}
tellraw @s {"text":"▸ [4] 核心 / 调试     → /trigger rims_help set 4","color":"yellow"}
tellraw @s {"text":"▸ [5] 伤害追溯       → /trigger rims_help set 5","color":"yellow"}
tellraw @s {"text":"ver0.9.1+20261224-221147  |  pubb · bridge · colorparty · swon · rims · probe","color":"gray","italic":true}
