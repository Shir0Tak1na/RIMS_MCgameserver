# 备场超时：不再等，按当前场地强制入场（PUBB 大厅 20 秒兜底）
tellraw @a {"text":"[RIMS] 备场超时，强制入场。","color":"red"}
function rims:plan/enter
