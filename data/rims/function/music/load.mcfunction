# ============================================================
# 音乐播放（rims:music）
#   资源包 rims_basic_resource 的 assets/extrarims/sounds.json 已注册 music.* 事件，
#   这里只负责「什么时候放哪首、什么时候停」，不复制音频文件。
#   播放在每个玩家自己的位置；停止只停本系统放过的曲子，不动原版背景音乐。
#   曲目表、触发点、加曲步骤见 docs/音乐播放.md
# ============================================================
scoreboard objectives add rims_music dummy "RIMS Music"
data modify storage rims:music job set value {id:"extrarims:music.aiobahn_81_velvet_wake"}
scoreboard players set music_cue rims_music 0
scoreboard players set music_playing rims_music 0
data remove storage rims:music pending
# /reload 后上一轮可能还在响：先停一遍
function rims:music/stop
