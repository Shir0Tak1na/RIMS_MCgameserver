# 中途加入的一个人：补进人少的一队（人数相同先红），倒计时/对局中还要立刻进场
# assign_red / assign_blue 互斥，不会出现双队标；它们同时把 #r/#b 加一，
# 所以同一 tick 里连进多个人也能继续往人少的那一队补
execute if score #r br_tmp <= #b br_tmp run function bridge:game/assign_red
execute if score #r br_tmp > #b br_tmp run function bridge:game/assign_blue
# 倒计时（2）与对局中（3）要立刻入场：队伍已在 start_build 建好，场地也已还原
# 建场（1）只补队标 —— 这时 bridge_red / bridge_blue 还没建队、场地还没还原，交给 start_build 统一处理
execute if score state br_state matches 2..3 if entity @s[tag=br_red] run function bridge:game/join_red_now
execute if score state br_state matches 2..3 if entity @s[tag=br_blue] run function bridge:game/join_blue_now
