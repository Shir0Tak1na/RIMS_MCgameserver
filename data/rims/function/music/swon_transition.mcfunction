# cue 3 · 天弃之子转场时间：omen / vice 每次随机一首
# 只在这 10 秒转场里放：转场结束（active_start / final/wait_start）会 stop
scoreboard players set music_cue rims_music 3
scoreboard players set #r rims_music 0
execute store result score #r rims_music run random value 1..2
execute if score #r rims_music matches 1 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_omen"
execute if score #r rims_music matches 2 run data modify storage rims:music job.id set value "extrarims:music.aiobahn_81_vice"
execute if score #r rims_music matches 1..2 run function rims:music/play with storage rims:music job
