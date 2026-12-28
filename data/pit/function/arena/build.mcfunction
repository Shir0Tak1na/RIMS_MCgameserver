# 必须用 execute in pit:arena 调用；坐标为维度内绝对方块坐标（min_y=-64，初始表层 y=0）。
# 顶层步道统一铺装，作为坑口。
fill -56 0 -56 56 0 56 polished_andesite
# 自上而下挖出五层两格落差。每层先铺整面，再挖掉下一层内圈，留下八格宽的环形平台。
fill -48 -1 -48 48 0 48 air
fill -48 -2 -48 48 -2 48 polished_andesite
fill -40 -3 -40 40 -2 40 air
fill -40 -4 -40 40 -4 40 cobbled_deepslate
fill -32 -5 -32 32 -4 32 air
fill -32 -6 -32 32 -6 32 stone_bricks
fill -24 -7 -24 24 -6 24 air
fill -24 -8 -24 24 -8 24 polished_deepslate
fill -16 -9 -16 16 -8 16 air
fill -16 -10 -16 16 -10 16 deepslate_tiles
# 坑底中央徽记（仅装饰，不阻挡通行）。
fill -3 -10 -3 3 -10 3 polished_blackstone
fill -1 -10 -1 1 -10 1 gold_block
# 坑口外墙：高六格，普通跳跃无法越出；顶沿加深色压顶。
fill -57 1 -57 57 6 -57 stone_bricks
fill -57 1 57 57 6 57 stone_bricks
fill -57 1 -56 -57 6 56 stone_bricks
fill 57 1 -56 57 6 56 stone_bricks
fill -57 6 -57 57 6 -57 polished_blackstone
fill -57 6 57 57 6 57 polished_blackstone
fill -57 6 -56 -57 6 56 polished_blackstone
fill 57 6 -56 57 6 56 polished_blackstone
