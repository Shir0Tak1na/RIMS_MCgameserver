$data modify storage swon:runtime event set value {cat:"$(cat)",expires:$(expires),max:$(max),pick:0}
$execute store result storage swon:runtime event.pick int 1 run random value 0..$(max)
function swon:disaster/plan/choose_entry with storage swon:runtime event
