# 非消耗品的使用：开始使用后 60t 再清同名物品（食物/药水由 consume_item 提前清并取消这里的计时）
execute as @a[tag=swon_alive,scores={swon_ext_use=1..}] run scoreboard players add @s swon_ext_use 1
execute as @a[tag=swon_alive,scores={swon_ext_use=60..}] run function swon:disaster/item_used/deferred_clear
