# 测试用：以你脚下为中心跑一遍"真实"的地面物资刷新（30 个点撒在 110 格内）
# 用法： /function opencase:loot/test_zone
# ⚠ 会先删掉现有的 zonez_centre 标记；对局进行中不要用
scoreboard objectives add safe_zone dummy "Safe Zone"
kill @e[type=armor_stand,tag=zonez_centre,limit=10]
execute at @s run summon armor_stand ~ ~ ~ {Tags:["zonez_centre"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true}
tellraw @s {"text":"[Loot] 开始撒点（约 2 秒后放箱子）...","color":"gold"}
function opencase:loot/spawn
