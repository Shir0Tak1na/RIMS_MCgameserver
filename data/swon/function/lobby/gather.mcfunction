# 大厅等待（PUBB 同款流程）：报名的人拉回等待区、清背包与药水、切冒险，等人齐再发车
execute in minecraft:overworld run tp @a[tag=swon_participant] -361 92 -307 180 0
execute as @a[tag=swon_participant] run function swon:lobby/clear_one
