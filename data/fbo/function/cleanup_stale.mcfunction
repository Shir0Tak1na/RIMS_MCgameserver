execute unless score #state fbo_state matches 1..3 run return 0
execute as @a[tag=fbo_participant] unless score @s rims_roster = #fbo_session rims_roster run function fbo:cleanup_stale_one
execute as @a[tag=fbo_alive] unless score @s rims_roster = #fbo_session rims_roster run function fbo:cleanup_stale_one
