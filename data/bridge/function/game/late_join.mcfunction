# late_join=1：把已经身处 bridge:arena、尚未编队的存活/冒险玩家补进「人少的那队」；主世界与其他维度不抓人
#   1..2（建场 / 倒计时）：只补队标，start_build 会统一传送、发 kit
#   2（倒计时）：补队标后立刻进场（这时队伍与场地都已就绪）
#   3（对局中）：同上，进来就能打
# 人数取自 #r / #b：#r/#b 由 split 建立，对局中每 tick 由 check_players 刷新
# 用 survival / adventure 两条筛选，避免同一选择器里写两遍 gamemode=
execute if score state br_state matches 1..2 as @a[gamemode=survival,tag=!br_red,tag=!br_blue,distance=0..] run function bridge:game/join_now
execute if score state br_state matches 1..2 as @a[gamemode=adventure,tag=!br_red,tag=!br_blue,distance=0..] run function bridge:game/join_now
execute if score state br_state matches 3 as @a[gamemode=survival,tag=!br_red,tag=!br_blue,distance=0..] run function bridge:game/join_now
execute if score state br_state matches 3 as @a[gamemode=adventure,tag=!br_red,tag=!br_blue,distance=0..] run function bridge:game/join_now
