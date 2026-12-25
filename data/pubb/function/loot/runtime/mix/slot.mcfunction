$execute if items $(item_target) $(slot) *[minecraft:custom_data~{rims_mix:1}] run function pubb:loot/runtime/mix/begin
$execute if items $(item_target) $(slot) *[minecraft:custom_data~{rims_mix:1}] run item modify $(item_target) $(slot) {"type":"minecraft:set_components","components":{"minecraft:custom_data":{}}}
