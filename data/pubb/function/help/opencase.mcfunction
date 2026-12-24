# 空投 + 地面物资索引页
tellraw @s {"text":"基础物资：地图中心半径 116 格内随机撒点（水面/半砖/花草上也会刷）。按可调的起始档权重选择 Rare / Epic / Legendary（默认 6:3:1）作为箱子的起始档；箱内每次抽取独立以 10% 改从下一档的同一类别池抽取，仅 Rare 起抽升到 Epic 后可在同一次再以 10% 升到 Legendary；空投不升档。","color":"gray","italic":true}
tellraw @s {"text":"▸ 测试：摆 3 个测试箱  /function pubb:loot/test","color":"#95ffe9","click_event":{"action":"run_command","command":"/function pubb:loot/test"},"hover_event":{"action":"show_text","value":"面前摆 Rare / Epic / Legendary 起始档测试箱各一个，箱内每次抽取独立判定"}}
