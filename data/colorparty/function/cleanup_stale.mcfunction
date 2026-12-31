execute unless score state cp_state matches 1..6 run return 0
execute as @a[tag=cp_joined] unless score @s rims_roster = #cp_session rims_roster run function colorparty:cleanup_stale_one
execute as @a[tag=cp_alive] unless score @s rims_roster = #cp_session rims_roster run function colorparty:cleanup_stale_one
execute as @a[tag=cp_eliminated] unless score @s rims_roster = #cp_session rims_roster run function colorparty:cleanup_stale_one
