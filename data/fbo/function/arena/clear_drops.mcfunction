# 只在 fbo:arena 调用。这个维度由 FBO 独占，只清本玩法产生的物品/箭/末影珍珠实体。
kill @e[type=minecraft:item]
kill @e[type=minecraft:arrow]
kill @e[type=minecraft:ender_pearl]
# 一并清除末影珍珠落地可能产生的末影螨（生成后的下一 tick 也会在日常循环中清除）。
kill @e[type=minecraft:endermite]
