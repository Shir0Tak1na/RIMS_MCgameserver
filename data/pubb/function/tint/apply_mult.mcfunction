# （macro）{attr,id,value} —— 按「乘算」施加属性修饰符（add_multiplied_total）
# 与 tint/apply（add_value 白值）分开：白值加在总和上，乘算把总和再乘 (1+value)
$attribute @s $(attr) modifier add $(id) $(value) add_multiplied_total
