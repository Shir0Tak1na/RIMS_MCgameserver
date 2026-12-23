# 音乐状态： /function rims:music/status
tellraw @s {"text":"──────── 音乐 ────────","color":"#95ffe9","bold":true}
tellraw @s [{"text":"cue：","color":"gray"},{"score":{"name":"music_cue","objective":"rims_music"}},{"text":"（0大厅 2开始 3缩圈/转场 4最终 5死斗）  播放中：","color":"gray"},{"score":{"name":"music_playing","objective":"rims_music"}}]
tellraw @s [{"text":"当前 / 最近曲目：","color":"gray"},{"nbt":"job.id","storage":"rims:music","color":"aqua"}]
