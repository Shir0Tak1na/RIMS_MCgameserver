# 掉线上线时发现心跳已过期：友好提示并释放占位（不误删仍在线者的候场）。
tellraw @s [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"你因掉线或离开，报名候场名额已释放，请重新报名。","color":"yellow"}]
function rims:signup/consume
