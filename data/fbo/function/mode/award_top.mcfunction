# #top_att 为攻击者 fbo_slot；@s 仍是被击落者（带 fbo_fall_victim 标签用于提示）。
execute as @a[tag=fbo_participant] if score @s fbo_slot = #top_att fbo_tmp run function fbo:mode/give_point
