# 天弃之子离线残留身份清理：由 rims:tick 每 tick 调用。
execute as @a[tag=swon_participant] unless score @s rims_roster = #swon_session rims_roster run function swon:cleanup_stale_one
execute as @a[tag=swon_alive] unless score @s rims_roster = #swon_session rims_roster run function swon:cleanup_stale_one
execute as @a[tag=swon_in_arena] unless score @s rims_roster = #swon_session rims_roster run function swon:cleanup_stale_one
# 空闲/报名期：即使会话号相同，前一局残留身份也一律清走。
execute unless score #state swon_state matches 1..5 run as @a[tag=swon_participant] run function swon:cleanup_stale_one
execute unless score #state swon_state matches 1..5 run as @a[tag=swon_alive] run function swon:cleanup_stale_one
execute unless score #state swon_state matches 1..5 run as @a[tag=swon_in_arena] run function swon:cleanup_stale_one
