execute if score #border_target swon_tmp matches 17.. run function swon:disaster/effects/main/earthquake/fissure_point
execute unless score #border_target swon_tmp matches 17.. run function swon:disaster/random_point
function swon:disaster/effects/main/earthquake/fissure with storage swon:runtime current
function swon:disaster/effects/main/earthquake/drop with storage swon:runtime current
