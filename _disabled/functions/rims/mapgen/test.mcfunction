# 单格测试：在西北角放一个 jungle，回报成功与否
# 1 = 放置成功，0 = 找不到结构或被阻挡
scoreboard objectives add mapgen dummy "MapGen"
forceload add -239 -239 -208 -208
execute store success score mg_ok mapgen run place template minecraft:jungle -239 101 -239 none
forceload remove -239 -239 -208 -208
tellraw @a {"text":"测试 minecraft:jungle @ -239 101 -239 → ","color":"gold","extra":[{"score":{"name":"mg_ok","objective":"mapgen"}},{"text":"（1=成功 / 0=失败）"}]}
