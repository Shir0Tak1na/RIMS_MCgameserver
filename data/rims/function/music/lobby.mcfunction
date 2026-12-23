# cue 0 · 通用大厅等待：velvet / grim / mad / last wake 每次随机一首
scoreboard players set music_cue rims_music 0
scoreboard players set #r rims_music 0
execute store result score #r rims_music run random value 1..4
execute if score #r rims_music matches 1 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_velvet_wake"
execute if score #r rims_music matches 2 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_grim_wake"
execute if score #r rims_music matches 3 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_mad_wake"
execute if score #r rims_music matches 4 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_last_wake"
execute if score #r rims_music matches 1..4 run function rims:music/play with storage rims:music job
