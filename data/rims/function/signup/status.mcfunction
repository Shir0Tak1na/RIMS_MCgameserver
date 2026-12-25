# 显示当前 #game 的报名配置与在线人数（先由玩法 status 写好 limits）
function rims:signup/count
tellraw @s [{"text":"[报名] ","color":"gold","bold":true},{"text":"当前候场/报名 ","color":"gray"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"white"},{"text":" 人（最少 ","color":"gray"},{"score":{"name":"#min","objective":"rims_signup"},"color":"white"},{"text":" 人，最多 ","color":"gray"},{"score":{"name":"#max","objective":"rims_signup"},"color":"white"},{"text":" 人）","color":"gray"}]
