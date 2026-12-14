# 空投 + 地面物资索引页
tellraw @s {"text":"基础物资：地图中心半径 116 格内随机撒点（水面/半砖/花草上也会刷），rich:medium:poor = 1:3:6","color":"gray","italic":true}
tellraw @s {"text":"▸ 测试：摆 3 个测试箱  /function opencase:loot/test","color":"#95ffe9","click_event":{"action":"run_command","command":"/function opencase:loot/test"},"hover_event":{"action":"show_text","value":"面前摆 poor/medium/rich 各一个"}}
