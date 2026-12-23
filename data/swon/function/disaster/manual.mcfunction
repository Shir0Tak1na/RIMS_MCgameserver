tellraw @s {"text":"── 天弃之子：手动灾害计划 ──","color":"gold","bold":true}
tellraw @s {"text":"下一阶段的手动计划会覆盖随机计划；id 为 main/、add/ 或 clause/ 前缀加注册名，tier 填 1～3。expires 是绝对阶段号，999 表示持续整局。","color":"gray"}
tellraw @s {"text":"/data modify storage swon:runtime manual.entries set value [{id:\"main/meteor\",cat:\"main\",tier:3,expires:999},{id:\"add/famine\",cat:\"add\",tier:2,expires:999},{id:\"clause/seer\",cat:\"clause\",tier:1,expires:999}]","color":"aqua"}
tellraw @s {"text":"默认沿用 PUBB 水平面 y=64 与维度底部 y=-64。地图不同可设置：scoreboard players set #swon_waterline swon_tmp <Y>；scoreboard players set #swon_lava_base swon_tmp <Y>","color":"yellow"}
tellraw @s {"text":"一次性计划在下一次转场准备时消费；清除手动计划：/data remove storage swon:runtime manual.entries","color":"yellow"}
