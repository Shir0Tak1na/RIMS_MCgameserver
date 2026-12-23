# cue 4 · PUBB 最终阶段开始：reckoning / omen 每次随机一首
scoreboard players set music_cue rims_music 4
scoreboard players set #r rims_music 0
execute store result score #r rims_music run random value 1..2
execute if score #r rims_music matches 1 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_reckoning"
execute if score #r rims_music matches 2 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_omen"
execute if score #r rims_music matches 1..2 run function rims:music/play with storage rims:music job
