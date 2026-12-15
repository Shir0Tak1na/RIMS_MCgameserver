# @s = 受害者：PUBB 自己的伤害飘字（text_display），读 trace 算好的 #d_total（×100）
# 飘字是挂在 pubb:arena 里的实体，别的玩法的场地不要触发它（钩子是全场共用的一份配置）
execute if dimension pubb:arena run function pubb:damage/show
