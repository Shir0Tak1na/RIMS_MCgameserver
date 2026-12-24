execute if items entity @s contents minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run return run function pubb:tracker/dropped_restore
execute if items entity @s contents minecraft:recovery_compass[minecraft:custom_data~{rims_tracker:true}] run function pubb:tracker/dropped_random
