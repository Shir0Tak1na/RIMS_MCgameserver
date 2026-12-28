# 跨玩法征召：以即将入场/被拉进其他玩法的玩家为 @s
# 若玩家正在天坑对局中，按天坑正常离场规则退出（保留持久战绩/档案，清会话临时状态并回主世界等待区）；
# 天坑会话随后由 pit:leave 内的 check_empty 决定继续或正常结算。普通玩家（无 pit_player）什么都不做、不提示。
execute unless entity @s[tag=pit_player] run return 0
function pit:leave
