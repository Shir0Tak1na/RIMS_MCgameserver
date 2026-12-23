# @s = 攻击者。先找他已在的 swon_t<N> 队：找到就沿用原队 id，没队伍才用 @s trace_id 新建。
# 旧写法固定用 @s trace_id → 非邀请人的队员再邀请人会新建另一支队，把原队友甩掉（还绕过 2 人上限）。
scoreboard players set #alliance_team swon_tmp 0
scoreboard players set #alliance_scan swon_tmp 0
scoreboard players operation #alliance_scan_max swon_tmp = #next swon_id
function swon:disaster/player_attack/alliance_find
execute if score #alliance_team swon_tmp matches 0 run scoreboard players operation #alliance_team swon_tmp = @s trace_id
execute store result storage swon:runtime alliance.id int 1 run scoreboard players get #alliance_team swon_tmp
function swon:disaster/player_attack/alliance_join with storage swon:runtime alliance
