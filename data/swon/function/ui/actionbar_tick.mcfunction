# ui/update 每 5 tick 调用一次；每 8 次（40 tick）换一条持续灾害
scoreboard players add #ab_clock swon_tmp 1
execute if score #ab_clock swon_tmp matches ..7 run return 0
scoreboard players set #ab_clock swon_tmp 0
execute store result score #ab_n swon_tmp run data get storage swon:runtime active
scoreboard players set #ab_found swon_tmp 0
scoreboard players set #ab_scan swon_tmp 0
execute if score #ab_n swon_tmp matches 1.. run function swon:ui/actionbar_select
