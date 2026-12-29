# 扫描当前背包/快捷栏/副手里的预览物品位置，持久化保存到 players.p<uid>.<kit>，并恢复原背包
execute unless entity @s[tag=rims_layout_editing] run tellraw @s {"text":"[布局] 你当前未处于物品栏编辑模式。","color":"gray"}
execute unless entity @s[tag=rims_layout_editing] run return 0
function rims:layout/ensure_uid
data remove storage rims:layout work.kit
data remove storage rims:layout work.kit_label
function rims:layout/_load_active with storage rims:layout work
execute unless data storage rims:layout work.kit run function rims:layout/cancel_silent
execute unless data storage rims:layout work.kit run return 0
# 先继承旧配置（若编辑时不小心丢了某件预览物品，该物品保持原位置不丢失）
data modify storage rims:layout work.map set value {}
function rims:layout/_load_existing_map with storage rims:layout work
# 扫描 0..35 槽位
data modify storage rims:layout work.list set from entity @s Inventory
function rims:layout/_save_loop
# 扫描副手（经由同 tick 临时矿车中转）
execute at @s run summon minecraft:chest_minecart ~ ~ ~ {Tags:["rims_layout_tmp"],Invulnerable:1b,NoGravity:1b}
execute at @s run item replace entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] container.0 from entity @s weapon.offhand
execute at @s if data entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items[0].components."minecraft:custom_data".rims_layout_key run function rims:layout/_save_offhand
execute at @s run data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items set value []
execute at @s run kill @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..]
# 持久化写入
function rims:layout/_persist_map with storage rims:layout work
# 还原原背包并退出编辑态
function rims:layout/backup_restore
tag @s remove rims_layout_editing
playsound minecraft:entity.experience_orb.pickup master @s ~ ~ ~ 0.8 1.2
tellraw @s [{"text":"[布局] ","color":"gold","bold":true},{"text":"已保存 ","color":"green"},{"nbt":"work.kit_label","storage":"rims:layout","color":"aqua","bold":true},{"text":" 的自定义物品栏顺序，并已恢复原背包！","color":"green"}]
