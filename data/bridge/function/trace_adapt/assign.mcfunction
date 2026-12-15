# @s = 参赛者：没有编号就发一个（trace 只用它在场内配对，不要求等于队伍/其它编号）
scoreboard players add #br_trace_id br_tmp 1
scoreboard players operation @s trace_id = #br_trace_id br_tmp
