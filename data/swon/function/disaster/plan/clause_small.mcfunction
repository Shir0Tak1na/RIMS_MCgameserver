execute store result score #chance swon_tmp run random value 1..100
execute if score #chance swon_tmp <= cfg_small swon_cfg run function swon:disaster/plan/choose_clause
