advancement revoke @s only pubb:killfeed/hurt
tag @s add kf_hurt
# 只保留 2 tick 的受伤窗口，减少把伤害算到旁边刚挨打的人身上
scoreboard players set @s kf_hit 2
# 伤害瞬间就把这一下掉了多少记下来（致死那一击也能拿到准确数值）
function trace:hurt
