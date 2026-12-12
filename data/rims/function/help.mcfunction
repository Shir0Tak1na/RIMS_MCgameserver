# 主索引：三条常用命令 + 子页入口
tellraw @s {"text":"══════════ R.I.M.S. 命令索引 ══════════","color":"#95ffe9","bold":true}
tellraw @s {"text":"▸ /function rims:start    一条指令打完一整局","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function rims:start"}}
tellraw @s {"text":"▸ /function rims:status   看现在跑到哪一步","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function rims:status"}}
tellraw @s {"text":"▸ /function rims:stop     中途停掉并归位","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function rims:stop"}}
tellraw @s {"text":"▸ /function rims:diag     详细诊断","color":"green","click_event":{"action":"copy_to_clipboard","value":"/function rims:diag"}}
tellraw @s {"text":"▸ /function rims:cfg      游戏内调参（可点击）","color":"aqua","click_event":{"action":"copy_to_clipboard","value":"/function rims:cfg"}}
tellraw @s {"text":"▸ 属性面板 → /trigger rims_stats set 1；伤害加成 → set 2","color":"aqua"}
tellraw @s {"text":" "}
tellraw @s {"text":"▸ [2] 安全区 / 缩圈   → /trigger rims_help set 2","color":"yellow"}
tellraw @s {"text":"▸ [3] 空投 / 物资     → /trigger rims_help set 3","color":"yellow"}
tellraw @s {"text":"▸ [4] 核心 / 调试     → /trigger rims_help set 4","color":"yellow"}
tellraw @s {"text":"ver0.6.0  |  zonez · opencase · drop · rims","color":"gray","italic":true}
