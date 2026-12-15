# （macro）@s = 攻击者：只报「实际打出 / 本应打出」的百分比，明细全在淘汰公示与面板里
# 分母 =「基础 + 武器自带」（木剑 4.0）：护甲/抗性/蓄力/虚弱压低它，力量/锭剑/燧石/暴击抬高它
# 颜色按方向：高于 100% 绿、低于 100% 红、正好 100% 灰（三行都带同一个守卫，最后命中的那条生效）
$execute if score #pct trace_vals matches 1001.. run title @s actionbar {"text":"","extra":[{"text":"命中 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":" · ","color":"dark_gray"},{"text":"$(pcti).$(pctt)","color":"#55ff55"},{"text":"%","color":"#55ff55"}]}
$execute if score #pct trace_vals matches ..999 run title @s actionbar {"text":"","extra":[{"text":"命中 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":" · ","color":"dark_gray"},{"text":"$(pcti).$(pctt)","color":"#ff5555"},{"text":"%","color":"#ff5555"}]}
$execute if score #pct trace_vals matches 1000 run title @s actionbar {"text":"","extra":[{"text":"命中 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":" · ","color":"dark_gray"},{"text":"$(pcti).$(pctt)","color":"gray"},{"text":"%","color":"gray"}]}
