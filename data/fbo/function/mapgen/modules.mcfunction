# FBO MapGen | 模块注册表：新增随机地图时，复制一个 arena/ 生成函数，再在下面追加一行。
# 字段：id=唯一短名，name=聊天栏显示名，w=正整数权重，fn=以 fbo:arena 为执行维度的整图生成函数。
scoreboard objectives add fbo_mapgen dummy
data modify storage fbo:mapgen modules set value []
data modify storage fbo:mapgen modules append value {id:"pillars",name:"四柱竞技场",w:40,fn:"fbo:mapgen/arena/pillars"}
data modify storage fbo:mapgen modules append value {id:"moat",name:"环形护城河",w:30,fn:"fbo:mapgen/arena/moat"}
data modify storage fbo:mapgen modules append value {id:"ziggurat",name:"阶梯神庙",w:30,fn:"fbo:mapgen/arena/ziggurat"}
function fbo:mapgen/sum
