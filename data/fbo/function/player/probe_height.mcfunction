# 以存活玩家为 @s：把当前 Y 坐标写入 fbo_py，供淘汰线判断。
execute store result score @s fbo_py run data get entity @s Pos[1] 1
