# 按类别选颜色：主刑红 / 附加刑金 / 条款黄
execute if data storage swon:ui cur{cat:"main"} run function swon:ui/title_main with storage swon:ui cur
execute if data storage swon:ui cur{cat:"add"} run function swon:ui/title_add with storage swon:ui cur
execute if data storage swon:ui cur{cat:"clause"} run function swon:ui/title_clause with storage swon:ui cur
execute unless data storage swon:ui cur.cat run function swon:ui/title_main with storage swon:ui cur
