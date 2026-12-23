execute in swon:arena if data storage swon:runtime active[{id:"main/zombie_tide"}] run time set midnight
execute in swon:arena if data storage swon:runtime active[{id:"main/necro_fest"}] run time set midnight
execute in swon:arena if data storage swon:runtime active[{id:"main/death_star"}] run time set midnight
execute in swon:arena unless data storage swon:runtime active[{id:"main/zombie_tide"}] unless data storage swon:runtime active[{id:"main/necro_fest"}] unless data storage swon:runtime active[{id:"main/death_star"}] run time set day
execute if data storage swon:runtime active[{id:"add/thunderstorm"}] run weather thunder 999999
execute unless data storage swon:runtime active[{id:"add/thunderstorm"}] if data storage swon:runtime active[{id:"main/acid_rain"}] run weather rain 999999
execute unless data storage swon:runtime active[{id:"add/thunderstorm"}] unless data storage swon:runtime active[{id:"main/acid_rain"}] unless score #world_saved swon_tmp matches 1 run weather clear
execute unless data storage swon:runtime active[{id:"add/thunderstorm"}] unless data storage swon:runtime active[{id:"main/acid_rain"}] if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 0 run weather clear
execute unless data storage swon:runtime active[{id:"add/thunderstorm"}] unless data storage swon:runtime active[{id:"main/acid_rain"}] if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 1 run weather rain 999999
execute unless data storage swon:runtime active[{id:"add/thunderstorm"}] unless data storage swon:runtime active[{id:"main/acid_rain"}] if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 2 run weather thunder 999999
function swon:disaster/event/reconcile_difficulty
