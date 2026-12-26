# /function pit:help：规则与可点击命令索引。
tellraw @s {"text":"════ 天坑 The Pit ════","color":"gold","bold":true}
tellraw @s [{"text":"/function pit:start","color":"green","click_event":{"action":"run_command","command":"/function pit:start"},"hover_event":{"action":"show_text","value":"管理员开启 signup_time 秒报名；人数达标自动发车"}},{"text":" 开启报名（管理员；默认 60 秒，人数达标自动发车）","color":"yellow"}]
tellraw @s [{"text":"/function pit:join","color":"green","click_event":{"action":"run_command","command":"/function pit:join"},"hover_event":{"action":"show_text","value":"非对局中：加入报名/候场（需在主世界）；对局运行中：在主世界中途加入战斗，并先恢复计时/侧栏"}},{"text":" 加入报名/候场（对局中主世界可中途加入战斗）","color":"yellow"}]
tellraw @s [{"text":"/function pit:leave","color":"green","click_event":{"action":"run_command","command":"/function pit:leave"},"hover_event":{"action":"show_text","value":"报名阶段退出候场；对局中单独离场并返回主世界（保留战绩），场内无人时自动结束对局"}},{"text":" 退出报名/候场，或在对局中单独离场（保留战绩）","color":"yellow"}]
tellraw @s [{"text":"/function pit:shop","color":"green","click_event":{"action":"run_command","command":"/function pit:shop"},"hover_event":{"action":"show_text","value":"用击杀赚取的金币购买补给"}},{"text":" 打开补给商店","color":"yellow"}]
tellraw @s [{"text":"/function pit:prestige","color":"green","click_event":{"action":"run_command","command":"/function pit:prestige"},"hover_event":{"action":"show_text","value":"满级后重置等级，换取更强生命祝福"}},{"text":" 满级转生","color":"yellow"}]
tellraw @s [{"text":"/function pit:status","color":"gray","click_event":{"action":"run_command","command":"/function pit:status"},"hover_event":{"action":"show_text","value":"查看对局状态"}},{"text":" 查看状态 · ","color":"gray"},{"text":"/function pit:stop","color":"red","click_event":{"action":"run_command","command":"/function pit:stop"},"hover_event":{"action":"show_text","value":"管理员中止对局并疏散玩家"}},{"text":" 管理员中止","color":"gray"}]
tellraw @s [{"text":"玩法：","color":"gold","bold":true},{"text":"跳入五层环形天坑，击杀对手获得金币、经验与连杀加成。","color":"white"}]
tellraw @s [{"text":"提升：","color":"gold","bold":true},{"text":"经验满后自动升级并奖励金币；满级可转生，上限由管理员配置。","color":"white"}]
tellraw @s [{"text":"风险：","color":"gold","bold":true},{"text":"被击败会清空连杀并重置基础装备，已积累的金币、经验和击杀不会丢失。","color":"white"}]
tellraw @s [{"text":"报名：","color":"gold","bold":true},{"text":"管理员 pit:start 开启报名 → 玩家 pit:join 报名/打 pit:leave 退出 → 倒计时结束人数在 min_players..max_players 之间才自动建场发车；人数不足不发车、候场名单保留。对局开始后不能再报名，但主世界玩家可用 pit:join 中途加入战斗（先恢复计时/侧栏）。","color":"gray"}]
