tellraw @a {"text":"──── 物资说明 ────","color":"gold","bold":true}
tellraw @a {"text":"普通档 rarity：Rare → Epic → Legendary。发箱先按可调的起始档权重选起点，盒色/名称只标起点；箱内每次抽取独立以 10% 从下一档的同一类别池抽取。仅 Rare 起抽升到 Epic 后，同一次还可再以 10% 升到 Legendary。","color":"gray"}
tellraw @a {"text":"类别池：Weapon 武器 / Armor 盔甲 / Tool 工具 / Tactic 战术物品 / Material 原材料 / Block 方块 / Food 食物 / Ammo 弹药 / Potion 药水 / Artifact 神器。各类抽取次数与权重由源数据定义。","color":"gray"}
tellraw @a {"text":"物品提示显示稀有度（RARE | 稀有、EPIC | 史诗、LEGENDARY | 传说、ARTIFACT | 神器、LEGACY | 遗物）和物品类别。弓与弹药分池刷新，箭不再捆绑在弓上。","color":"gray"}
tellraw @a {"text":"普通三档的材料与食物逐件判定：每件先以 10% 变为异色；材料直接变对应异色，食物再等概率选择迅食 / 丰食 / 奇食。数量由原抽取规则决定。","color":"gray"}
tellraw @a {"text":"CarePackage 空投是独立特殊档，不参与升档。","color":"gray"}
tellraw @a {"text":"[返回物资设置]","color":"aqua","click_event":{"action":"run_command","command":"/function pubb:cfg/loot_menu"}}
