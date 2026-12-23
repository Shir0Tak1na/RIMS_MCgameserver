execute store result score #chance swon_tmp run random value 1..100
execute if score #chance swon_tmp <= cfg_arc_main swon_cfg run function swon:disaster/plan/choose_main_persistent
execute store result score #chance swon_tmp run random value 1..100
execute if score #chance swon_tmp <= cfg_arc_add swon_cfg run function swon:disaster/plan/choose_add_forever
execute store result score #chance swon_tmp run random value 1..100
execute if score #chance swon_tmp <= cfg_arc_clause swon_cfg run function swon:disaster/plan/choose_clause
