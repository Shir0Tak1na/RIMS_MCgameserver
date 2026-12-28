# 结算：按本局模式分支；to_death 最后存活者获胜，to_top 最高分获胜，之后统一清理并送回。
execute if score #mode fbo_tmp matches 0 run function fbo:mode/finish_to_death
execute if score #mode fbo_tmp matches 1 run function fbo:mode/finish_to_top
function fbo:event/on_finish
function fbo:game/cleanup
