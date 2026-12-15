# （macro，参数 = trace:data last）自伤淘汰：补上致死一击与当时的防御
scoreboard players operation #remain rims_kf = alive rims_game
scoreboard players remove #remain rims_kf 1
execute if score #remain rims_kf matches ..-1 run scoreboard players set #remain rims_kf 0
tellraw @a {"text":"┌──── 淘汰信息 ────","color":"gold","bold":true}
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@s","color":"#ff8080"},{"text":" 因","color":"gray"},{"text":"$(kind)","color":"yellow"},{"text":"（","color":"dark_gray"},{"text":"$(cause)","color":"gray"},{"text":"） 误伤了自己","color":"dark_gray"}]
# 致死一击：抗性真的折算过才带括号
$execute if score #pct trace_vals matches ..999 run tellraw @a [{"text":"│ 致死一击 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":"（本应 ","color":"gray"},{"text":"$(expi).$(expt)","color":"#b8b8b8"},{"text":" 的 ","color":"gray"},{"text":"$(pcti).$(pctt)%","color":"yellow"},{"text":"）","color":"gray"}]
$execute if score #pct trace_vals matches 1000.. run tellraw @a [{"text":"│ 致死一击 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"}]
$tellraw @a [{"text":"│ 防御：护甲 ","color":"gray"},{"text":"$(armi).$(armt)","color":"#b8b8b8"},{"text":"（减伤 ","color":"gray"},{"text":"$(redi).$(redt)%","color":"#b8b8b8"},{"text":"）","color":"gray"}]
$execute if score #tou trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"韧性 $(toui).$(tout)","color":"#b8b8b8"}]
$execute if score #reslv trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"抗性提升 $(rs)","color":"#b8b8b8"}]
$execute if score #abs trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"吸收 $(absi).$(abst)","color":"#b8b8b8"}]
tellraw @a [{"text":"│ 剩余：","color":"gray"},{"score":{"name":"#remain","objective":"rims_kf"}},{"text":" 人","color":"gray"}]
tellraw @a {"text":"└────────────────","color":"gold","bold":true}
