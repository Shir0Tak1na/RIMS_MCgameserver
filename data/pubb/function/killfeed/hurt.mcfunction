advancement revoke @s only pubb:killfeed/hurt
# 只在 PUBB 竞技场内标记受伤窗口并入账：全局成就对其他维度玩家也会触发，避免污染其他玩法的 trace 快照与 kf_hurt
execute unless dimension pubb:arena run return 0
tag @s add kf_hurt
# 只保留 2 tick 的受伤窗口，减少把伤害算到旁边刚挨打的人身上
scoreboard players set @s kf_hit 2
# 伤害瞬间就把这一下掉了多少记下来（致死那一击也能拿到准确数值）
function trace:hurt
