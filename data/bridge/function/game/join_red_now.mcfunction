# 对局中补进红队：入队 → 归位复活点 → 发 kit
team join bridge_red @s
function bridge:player/to_red
function bridge:kit/give
tellraw @s {"text":"[战桥] 你加入了红队（中途加入）。","color":"red"}
