# 场地图：沿用 PUBB 的生成办法 —— 48×48 岛屿模块随机铺 5×5 = 25 格，覆盖 x/z 0..239（240×240，中心 119.5）
# 模块注册表直接复用 pubb:mapgen/modules：同一批结构模板（pubb:<name>）与同一套 y 校准，不复制第二份
# 用法：/function swon:arena/build（大厅会在倒计时里自动跑一次；约 20 秒）
# 对局中禁止手动重建：灾害还在涨水/灌岩浆，边清边灌永远清不干净
execute if score #state swon_state matches 1..4 run tellraw @a {"text":"[天弃之子] 对局进行中不能重建场地：先 /function swon:stop（会清灾害并重建）。","color":"red"}
execute if score #state swon_state matches 1..4 run return 0
scoreboard objectives add swon_map dummy
scoreboard players set #5 swon_map 5
scoreboard players set #48 swon_map 48
scoreboard players set #15 swon_map 15
scoreboard players set #16 swon_map 16
scoreboard players set #25 swon_map 25
# 作废上一轮整条链，避免两次 build 叠图
schedule clear swon:arena/build
schedule clear swon:arena/clear_step
schedule clear swon:arena/step
schedule clear swon:arena/fill_under
schedule clear swon:arena/fill_under2
schedule clear swon:arena/fill_under3
schedule clear swon:arena/fill_under4
schedule clear swon:arena/done
data remove storage swon:arena job
scoreboard players add mg_gen swon_map 1
# 本轮建图的完成令牌：done 只接受与当前 mg_gen 相等的那一次（防陈旧回调把新计划标成就绪）
scoreboard players operation mg_gen_pending swon_map = mg_gen swon_map
scoreboard players set mg_ok swon_map 0
scoreboard players set mg_i swon_map 0
scoreboard players set mg_c swon_map 0
scoreboard players set #map_ready swon_map 0
# 地图版本：改过模块 y / 生成规则就 +1（当前 3：mangrove 两块统一 y=79），start 发现版本不符会自动重建（地形不是回滚的）
scoreboard players set #map_ver swon_map 0
scoreboard players set #map_dirty swon_map 1
# 模块表 + 总权重（#mg_total）
function pubb:mapgen/modules
data modify storage swon:arena modules set from storage pubb:mapgen modules
scoreboard players set #mg_total swon_map 0
data modify storage swon:arena sumq set from storage swon:arena modules
execute if data storage swon:arena sumq[0] run function swon:arena/sum
# 240×240 = 15×15 区块柱 = 225 根，正好在 forceload 的 256 上限内
execute in swon:arena run forceload add 0 0 239 239
schedule function swon:arena/clear_step 1t
