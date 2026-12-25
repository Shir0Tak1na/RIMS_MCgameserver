function pit:load
data modify storage pit:shop req set value {item:"minecraft:ender_pearl",price:"price_pearl",count:1,label:"末影珍珠 ×1"}
function pit:shop/buy with storage pit:shop req
