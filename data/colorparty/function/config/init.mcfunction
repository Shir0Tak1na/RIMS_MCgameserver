execute unless score wait_start cp_cfg matches 1.. run scoreboard players set wait_start cp_cfg 200
execute unless score wait_step cp_cfg matches 0.. run scoreboard players set wait_step cp_cfg 20
execute unless score wait_min cp_cfg matches 1.. run scoreboard players set wait_min cp_cfg 60
execute unless score min_tiles cp_cfg matches 1.. run scoreboard players set min_tiles cp_cfg 8
execute unless score fall_delay cp_cfg matches 1.. run scoreboard players set fall_delay cp_cfg 40
# 掉落缓冲：塌下去之后要再掉这么多格才判淘汰（0 会让「地板一消失就出局」，看不到下落过程）
execute unless score fall_buffer cp_cfg matches 0.. run scoreboard players set fall_buffer cp_cfg 3
execute unless score round_gap cp_cfg matches 0.. run scoreboard players set round_gap cp_cfg 20
execute unless score pvp cp_cfg matches 0..1 run scoreboard players set pvp cp_cfg 0
execute unless score regen_floor cp_cfg matches 0.. run scoreboard players set regen_floor cp_cfg 1
scoreboard players set #20 cp_tmp 20
scoreboard players set #3 cp_tmp 3
scoreboard players set #base_x cp_tmp -30
scoreboard players set #base_z cp_tmp -30
scoreboard players set #floor_y cp_tmp 200
# 淘汰线 = 地板 y - 掉落缓冲；站在地板上时脚在 floor_y+1，所以线一定在地板之下
scoreboard players operation #fall_min cp_tmp = #floor_y cp_tmp
scoreboard players operation #fall_min cp_tmp -= fall_buffer cp_cfg

scoreboard players set #one cp_tmp 1
scoreboard players set #neg1 cp_tmp -1

# 首回合的色块边长（格数）：4 → 每块 4×4 格；越小越碎，之后每回合 -1，最小 1
execute unless score clump_start cp_cfg matches 1.. run scoreboard players set clump_start cp_cfg 4

# 生成状态兜底（regen 会重算，这里给默认值，避免首 tick 读到 0）
scoreboard players set #gen_mode cp_tmp 0
scoreboard players set #n_chunks cp_tmp 1
scoreboard players set #area cp_tmp 1
# 大厅等待（秒）：对齐 PUBB 的 /function pubb:start 开局——先在大厅等倒计时，结束后才入场
execute unless score lobby_time cp_cfg matches 1.. run scoreboard players set lobby_time cp_cfg 60
# 报名人数上下限（普通 start 开启报名时使用；start/test 的直开测试不受下限阻挡）
execute unless score min_players cp_cfg matches 1.. run scoreboard players set min_players cp_cfg 2
execute unless score max_players cp_cfg matches 1.. run scoreboard players set max_players cp_cfg 100
