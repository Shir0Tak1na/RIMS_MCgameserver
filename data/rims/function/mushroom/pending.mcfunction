# 受害者：被玩家近战命中时留下 1 tick 的待处理标记，供攻击者函数配对目标
advancement revoke @s only rims:player/mushroom_hurt_player
tag @s add rims_mush_pending
