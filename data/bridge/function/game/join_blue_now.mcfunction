# 对局中补进蓝队：入队 → 归位复活点 → 发 kit
team join bridge_blue @s
function bridge:player/to_blue
function bridge:kit/give
tellraw @s {"text":"[战桥] 你加入了蓝队（中途加入）。","color":"blue"}
