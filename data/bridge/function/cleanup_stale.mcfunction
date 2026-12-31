# 清理不在本局 session 里的战桥身份标签。只在有战桥对局/备场时运行，避免误删空闲期预选队标。
execute unless score state br_state matches 1..5 run return 0
execute as @a[tag=br_red] unless score @s rims_roster = #br_session rims_roster run function bridge:cleanup_stale_one
execute as @a[tag=br_blue] unless score @s rims_roster = #br_session rims_roster run function bridge:cleanup_stale_one
execute as @a[tag=br_alive] unless score @s rims_roster = #br_session rims_roster run function bridge:cleanup_stale_one
execute as @a[tag=br_spec] unless score @s rims_roster = #br_session rims_roster run function bridge:cleanup_stale_one
