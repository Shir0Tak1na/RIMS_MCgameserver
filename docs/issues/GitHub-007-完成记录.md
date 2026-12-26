# GitHub Issue #7 完成记录：战利品极端抽取槽位上界

- 状态：已完成。
- 最终校验：`python tools/check_loot.py .` 的 `capacity upper bound by draw` 输出为
  `{'rare': 20, 'epic': 22, 'legendary': 24, 'carepackage': 23}`。
- 四档最坏栈数上界均 ≤ 27 格；普通三档不再是旧的 50/116/120 槽上界，空投含神器结果最坏 23 槽。
- 不可堆叠食物按单件产出并计入逐抽最坏栈数；`stack_limit_one_leaves: 1609`。
- 校验器仍输出同一条与战利品无关的既有 `data/fbo/loot_table/kit/wool.json` uniform 警告；不影响上述上界结论。
- 相关实现与验收：[战利品重设计实现验收快照（归档）](../archive/loot-redesign-2026-12-25/战利品重设计_实现验收_2026-12-25.md)、[tools/check_loot.py](../../tools/check_loot.py)。
