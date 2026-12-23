data modify storage swon:runtime entry set value {id:"",cat:"",tier:1,expires:999}
$data modify storage swon:runtime entry.id set from storage swon:registry $(cat)[$(pick)]
$data modify storage swon:runtime entry.cat set value "$(cat)"
$data modify storage swon:runtime entry.name set from storage swon:registry $(cat)_names[$(pick)]
$data modify storage swon:runtime entry.name_en set from storage swon:registry $(cat)_en[$(pick)]
$data modify storage swon:runtime entry.expires set value $(expires)
function swon:disaster/roll_tier
data modify storage swon:runtime entry.tier set from storage swon:runtime plan.tier
data modify storage swon:runtime plan.entries append from storage swon:runtime entry
