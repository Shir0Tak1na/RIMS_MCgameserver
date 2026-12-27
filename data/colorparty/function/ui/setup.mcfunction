bossbar remove colorparty:round
bossbar add colorparty:round {"text":"色盲派对"}
bossbar set colorparty:round color white
bossbar set colorparty:round style progress
bossbar set colorparty:round players @a
bossbar set colorparty:round visible true
function colorparty:ui/acquire_sidebar
scoreboard players set 回合 cp_hud 0
scoreboard players set 存活 cp_hud 0
