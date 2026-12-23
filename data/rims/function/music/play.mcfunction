# （macro）job.id = 声音事件 id
# 先停掉本系统所有曲目（避免两首叠着放），再给每个玩家在脚下播一遍
# 走 music（音乐音量）声道：跟原版背景音乐共用滑条，玩家可以单独调/关
# 注意：options.txt 里 soundCategory_music 目前是 0.0，必须把「音乐」滑条调上去才听得到
function rims:music/stop
$execute as @a at @s run playsound $(id) music @s ~ ~ ~ 1 1
scoreboard players set music_playing rims_music 1
