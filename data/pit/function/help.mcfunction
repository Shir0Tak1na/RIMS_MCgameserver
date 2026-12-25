# /function pit:help：规则与可点击命令索引。
tellraw @s {"text":"════ 天坑 The Pit ════","color":"gold","bold":true}
tellraw @s [{"text":"/function pit:join","color":"green","click_event":{"action":"run_command","command":"/function pit:join"},"hover_event":{"action":"show_text","value":"加入天坑；无对局时自动开启"}},{"text":" 加入或开启对局（需在主世界）","color":"yellow"}]
tellraw @s [{"text":"/function pit:leave","color":"green","click_event":{"action":"run_command","command":"/function pit:leave"},"hover_event":{"action":"show_text","value":"单独退出天坑并返回主世界；场内无人时自动结束对局"}},{"text":" 单独退出对局（保留战绩）","color":"yellow"}]
tellraw @s [{"text":"/function pit:shop","color":"green","click_event":{"action":"run_command","command":"/function pit:shop"},"hover_event":{"action":"show_text","value":"用击杀赚取的金币购买补给"}},{"text":" 打开补给商店","color":"yellow"}]
tellraw @s [{"text":"/function pit:prestige","color":"green","click_event":{"action":"run_command","command":"/function pit:prestige"},"hover_event":{"action":"show_text","value":"满级后重置等级，换取更强生命祝福"}},{"text":" 满级转生","color":"yellow"}]
tellraw @s [{"text":"/function pit:status","color":"gray","click_event":{"action":"run_command","command":"/function pit:status"},"hover_event":{"action":"show_text","value":"查看对局状态"}},{"text":" 查看状态 · ","color":"gray"},{"text":"/function pit:stop","color":"red","click_event":{"action":"run_command","command":"/function pit:stop"},"hover_event":{"action":"show_text","value":"管理员中止对局并疏散玩家"}},{"text":" 管理员中止","color":"gray"}]
tellraw @s [{"text":"玩法：","color":"gold","bold":true},{"text":"跳入五层环形天坑，击杀对手获得金币、经验与连杀加成。","color":"white"}]
tellraw @s [{"text":"提升：","color":"gold","bold":true},{"text":"经验满后自动升级并奖励金币；满级可转生，上限由管理员配置。","color":"white"}]
tellraw @s [{"text":"风险：","color":"gold","bold":true},{"text":"被击败会清空连杀并重置基础装备，已积累的金币、经验和击杀不会丢失。","color":"white"}]
