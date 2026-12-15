# 索引页：伤害追溯（通用层）
tellraw @s {"text":"════════ 伤害追溯 ════════","color":"#95ffe9","bold":true}
tellraw @s {"text":"▸ 每次挨打：受多少、敌攻多少、被甲/抗/吸收各吃掉多少","color":"gray"}
tellraw @s {"text":"▸ 每次命中：攻 15.4 由 基1.0 剑6.0 锭4.2 燧0.8 力3.0 余0.0 拼成","color":"gray"}
tellraw @s {"text":"▸ 淘汰公示：双方加成 + 击方↔受害方各自伤害 + 推演/实测差额","color":"gray"}
tellraw @s {"text":"▸ /trigger trace_panel set 1   我现在的攻/防加成明细","color":"aqua"}
tellraw @s {"text":"▸ /trigger trace_panel set 2   最近一次伤害的完整追溯","color":"aqua"}
tellraw @s {"text":"▸ /function trace:probe  追溯自检（只读）","color":"green"}
tellraw @s {"text":"玩法接入：给玩家打 tag=trace_on，写 trace_id / trace_att；文案与播报走 trace:data cfg 的钩子","color":"dark_gray","italic":true}
