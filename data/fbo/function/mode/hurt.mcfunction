# 受伤归因：@s = 受害者（minecraft:entity_hurt_player 成就奖励）。只在 to_top 对局中记录最后攻击者。
advancement revoke @s only fbo:mode/hurt
execute unless score #state fbo_state matches 1 run return 0
execute unless score #mode fbo_tmp matches 1 run return 0
execute unless entity @s[tag=fbo_participant,tag=fbo_alive] run return 0
scoreboard players set #hit_att fbo_tmp 0
execute on attacker if entity @s[tag=fbo_participant,tag=fbo_alive] run scoreboard players operation #hit_att fbo_tmp = @s fbo_slot
execute if score #hit_att fbo_tmp matches 1.. run function fbo:mode/record_hit
