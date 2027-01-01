tellraw @a {"text":"──── 缩圈与毒圈 ────","color":"gold","bold":true}
tellraw @a {"text":"距离型世界边界伤害已停用（cfg_bd* 不再可调，也不再生效）。","color":"gray"}
tellraw @a {"text":"基础伤害 D0（每个玩家每20ticks结算一次）：毒圈1 0.1 / 毒圈2 0.5 / 毒圈3 0.75 / 毒圈4 1.0 / 毒圈5 1.25 / 死斗 1.5；缩到0×0后 2.0","color":"aqua"}
tellraw @a {"text":"连续暴露倍率 M(t)=min(1+t/4000,3)；进安全区立即清零；无视护甲、保护附魔与抗性，吸收心照常吸收。","color":"aqua"}
tellraw @a {"text":"[返回]","color":"aqua","click_event":{"action":"run_command","command":"/function pubb:cfg/menu"}}
