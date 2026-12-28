# /function pit:shop：补给商店。价格从 pit_cfg 实时读取，购买入口共用 pit:shop/buy 宏。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
tellraw @s {"text":"════ 天坑补给商店 ════","color":"gold","bold":true}
tellraw @s [{"text":"金苹果 ×1 · ","color":"yellow"},{"score":{"name":"price_gapple","objective":"pit_cfg"}},{"text":" 金币 ","color":"gray"},{"text":"[购买]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop/buy/gapple"},"hover_event":{"action":"show_text","value":"花费金币购买一个金苹果"}}]
tellraw @s [{"text":"末影珍珠 ×1 · ","color":"yellow"},{"score":{"name":"price_pearl","objective":"pit_cfg"}},{"text":" 金币 ","color":"gray"},{"text":"[购买]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop/buy/pearl"},"hover_event":{"action":"show_text","value":"花费金币购买一个末影珍珠"}}]
tellraw @s [{"text":"牛排 ×4 · ","color":"yellow"},{"score":{"name":"price_steak","objective":"pit_cfg"}},{"text":" 金币 ","color":"gray"},{"text":"[购买]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop/buy/steak"},"hover_event":{"action":"show_text","value":"花费金币购买四个牛排"}}]
tellraw @s [{"text":"箭 ×16 · ","color":"yellow"},{"score":{"name":"price_arrows","objective":"pit_cfg"}},{"text":" 金币 ","color":"gray"},{"text":"[购买]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop/buy/arrows"},"hover_event":{"action":"show_text","value":"花费金币购买十六支箭"}}]
tellraw @s [{"text":"当前金币：","color":"gray"},{"score":{"name":"@s","objective":"pit_gold"}},{"text":"（仅限天坑对局中购买）","color":"dark_gray"}]
