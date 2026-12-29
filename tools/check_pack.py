#!/usr/bin/env python3
"""RIMS 数据包静态检查：函数引用 / 宏规则 / 内联 JSON。

对 data/ 下每个 .mcfunction 做以下检查：
  1. 引用的函数或函数标签必须存在（function / schedule function / hooks 表里的字符串 / #tag）
  2. 含 $( 的行必须以 $ 开头；以 $ 开头的行必须含 $(（宏规则，违反会让整个函数作废）
  3. tellraw / title / bossbar 的内联 JSON 必须能解析
  4. 所有命名空间 tags/function/**/*.json 里引用的函数/标签必须存在
  5. execute 的 score 条件不能把常量写成 `= 5` / `> 3`（应写 `matches 5` 或与另一个分数比较）
用法：python tools/check_pack.py [仓库根目录]
"""
import json
import re
import sys
from pathlib import Path

# 命令里合法函数 id
FUNC_ID = re.compile(r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")
# 引用：function <id>（排除 function $(f) 这种宏）
REF_FUNCTION = re.compile(r"(?:^|\s)function\s+([a-z0-9_.-]+:[a-z0-9_./-]+)")
REF_SCHEDULE = re.compile(r"\bschedule\s+(?:function|clear)\s+([a-z0-9_.-]+:[a-z0-9_./-]+)")
REF_FUNCTION_TAG = re.compile(r"(?:^|\s)function\s+#([a-z0-9_.-]+:[a-z0-9_./-]+)")
REF_SCHEDULE_TAG = re.compile(r"\bschedule\s+function\s+#([a-z0-9_.-]+:[a-z0-9_./-]+)")
# 内联 JSON 的命令
JSON_CMDS = ("tellraw", "title", "bossbar")


def load_functions(data_root: Path):
    funcs = set()
    for p in data_root.rglob("*.mcfunction"):
        rel = p.relative_to(data_root).with_suffix("")
        parts = rel.parts
        if len(parts) >= 3 and parts[1] == "function":
            ns = parts[0]
            path = "/".join(parts[2:])
            funcs.add(f"{ns}:{path}")
    return funcs


def load_function_tags(data_root: Path):
    """加载 <namespace>:<path> 形式的函数标签 id（路径 tags/function 下的 JSON，不含 #）。"""
    tags = set()
    for p in data_root.glob("*/tags/function/**/*.json"):
        rel = p.relative_to(data_root)
        parts = rel.parts
        if len(parts) >= 4 and parts[1] == "tags" and parts[2] == "function":
            path = "/".join(parts[3:])[:-len(".json")]
            tags.add(f"{parts[0]}:{path}")
    return tags


def tokenize(rest):
    """按空白切词，但保留 [] {} 里的空格（选择器 / JSON 内部）。"""
    toks, cur, depth, inq = [], "", 0, False
    for ch in rest:
        if inq:
            cur += ch
            if ch == '"':
                inq = False
            continue
        if ch == '"':
            inq = True
            cur += ch
            continue
        if ch in "[{":
            depth += 1
            cur += ch
            continue
        if ch in "]}":
            depth -= 1
            cur += ch
            continue
        if ch.isspace() and depth == 0:
            if cur:
                toks.append(cur)
                cur = ""
            continue
        cur += ch
    if cur:
        toks.append(cur)
    return toks


def check_json(line, where, errors):
    """取出 tellraw / title / bossbar 的 JSON 参数并解析；取不到就跳过。"""
    hits = list(re.finditer(r"(?<![\w:.])(tellraw|title|bossbar)\s", line))
    if not hits:
        return
    cmd = hits[-1].group(1)
    toks = tokenize(line[hits[-1].end():])
    if not toks:
        return
    if cmd == "tellraw":
        payload = " ".join(toks[1:])
    elif cmd == "title":
        payload = " ".join(toks[2:])
    else:
        payload = ""
        for i, tok in enumerate(toks):
            if tok == "add":
                payload = " ".join(toks[i + 2:])
                break
            if tok == "name":
                payload = " ".join(toks[i + 1:])
                break
    payload = payload.strip()
    if not payload:
        return
    try:
        json.loads(payload)
    except Exception as exc:  # noqa: BLE001
        errors.append(f"{where}: 内联 JSON 解析失败：{exc}  载荷={payload[:120]}")


def main():
    root = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent)
    data = root / "data"
    errors = []
    warnings = []
    funcs = load_functions(data)
    tag_ids = load_function_tags(data)
    if not funcs:
        print("找不到任何函数，检查路径：", data)
        return 1

    json_lines = 0
    macro_lines = 0
    ref_count = 0
    macro_funcs = set()
    hook_tables = {}
    for p in sorted(data.rglob("*.mcfunction")):
        rel = p.relative_to(root).as_posix()
        text = p.read_text(encoding="utf-8")
        for no, line in enumerate(text.splitlines(), 1):
            where = f"{rel}:{no}"
            stripped = line.strip()
            if not stripped or stripped.startswith("#"):
                # 注释里出现 $( 是允许的（不会被当宏行）
                continue
            if "$(" in line and not stripped.startswith("$"):
                errors.append(f"{where}: 含 $( 但不是宏行（行首缺 $）")
            if stripped.startswith("$"):
                macro_lines += 1
                rel_noext = rel[:-len(".mcfunction")]
                parts = rel_noext.split("/")
                if len(parts) >= 3 and parts[1] == "function":
                    macro_funcs.add(parts[0] + ":" + "/".join(parts[2:]))
                if "$(" not in line:
                    errors.append(f"{where}: 宏行里没有 $(变量)")
                else:
                    # 宏行不解析 JSON；跳过后续 JSON 检查
                    continue
            for m in REF_FUNCTION.finditer(line):
                ref_count += 1
                if m.group(1) not in funcs:
                    errors.append(f"{where}: 引用了不存在的函数 {m.group(1)}")
            for m in REF_SCHEDULE.finditer(line):
                ref_count += 1
                if m.group(1) not in funcs:
                    errors.append(f"{where}: schedule 了不存在的函数 {m.group(1)}")
            for m in REF_FUNCTION_TAG.finditer(line):
                ref_count += 1
                if m.group(1) not in tag_ids:
                    errors.append(f"{where}: 引用了不存在的函数标签 #{m.group(1)}")
            for m in REF_SCHEDULE_TAG.finditer(line):
                ref_count += 1
                if m.group(1) not in tag_ids:
                    errors.append(f"{where}: schedule 了不存在的函数标签 #{m.group(1)}")
            # 钩子表里的函数 id
            if "storage rims:plan hooks." in line and "set value" in line:
                game = line.split("storage rims:plan hooks.")[1].split(" ")[0]
                for s in re.findall(r'"([a-z0-9_.-]+:[a-z0-9_./-]+)"', line):
                    if s not in funcs:
                        errors.append(f"{where}: 钩子表引用了不存在的函数 {s}")
                    elif s in macro_funcs:
                        errors.append(f"{where}: 钩子 {s} 是宏函数，_call 会因缺参失败")
                    else:
                        target = data / s.split(":")[0] / "function" / (s.split(":")[1] + ".mcfunction")
                        body = target.read_text(encoding="utf-8") if target.is_file() else ""
                        for bad in ("rims:plan/open", "rims:plan/release"):
                            if bad in body:
                                errors.append(f"{where}: 钩子 {s} 里调用了 {bad}（会递归 / 抢槽位）")
                keys = set(re.findall(r'(\w+):"', line))
                hook_tables[game] = keys
            # execute store (result|success) score <targets> <objective> run …：只有两个参数。
            # 多写一个 objective（例如 `... @s rims_py rims_game run`）会让整条函数加载失败，但旧检查器查不到。
            for m in re.finditer(r"store (?:result|success) score \S+ \S+ (\S+)", line):
                if m.group(1) != "run":
                    errors.append(f"{where}: store result/success score 目标+objective 之后应为 run，发现了 {m.group(1)!r}（疑似多写参数）")
            # execute if/unless score <targets> <objective> <op> <常量> 不是合法语法；
            # 常量必须用 matches <range>（或把常量放进另一个分数再比较）。
            for m in re.finditer(
                r"\bscore\s+\S+\s+\S+\s+(?:=|<=|>=|<|>)\s+-?\d+(?=\s+(?:run|if|unless|as|at|in|positioned|rotated|facing|align|anchored|summon|on|store)\b)",
                line,
            ):
                errors.append(f"{where}: score 条件不能直接和常量比较 {m.group(0)!r}；请改用 matches <range> 或另一个分数")
            if any(cmd in line for cmd in JSON_CMDS):
                check_json(line, where, errors)
                json_lines += 1

    # 标签文件：覆盖所有命名空间（含 fbo 自己的地图接口标签）
    for p in sorted(data.glob("*/tags/function/**/*.json")):
        rel = p.relative_to(root).as_posix()
        try:
            doc = json.loads(p.read_text(encoding="utf-8"))
        except Exception as exc:  # noqa: BLE001
            errors.append(f"{rel}: JSON 解析失败：{exc}")
            continue
        values = doc.get("values", [])
        if not isinstance(values, list):
            errors.append(f"{rel}: values 必须是数组")
            continue
        for entry in values:
            if isinstance(entry, str):
                name = entry
            elif isinstance(entry, dict):
                name = entry.get("id")
            else:
                errors.append(f"{rel}: 无法识别的标签条目 {entry!r}")
                continue
            if not isinstance(name, str):
                errors.append(f"{rel}: 标签条目缺少字符串 id {entry!r}")
                continue
            if name.startswith("#"):
                if name[1:] not in tag_ids:
                    errors.append(f"{rel}: 标签引用了不存在的函数标签 {name}")
            elif name not in funcs:
                errors.append(f"{rel}: 标签引用了不存在的函数 {name}")

    required = {"admit", "build", "countdown_start", "countdown_tick", "hold", "enter", "abort"}
    for game in ("pubb", "bridge", "colorparty", "swon"):
        keys = hook_tables.get(game)
        if keys is None:
            errors.append(f"rims:plan/load: 缺少 {game} 的钩子表")
        elif keys != required:
            errors.append(f"rims:plan/load: {game} 钩子表缺 {sorted(required - keys)}，多 {sorted(keys - required)}")

    print(f"函数总数：{len(funcs)}")
    print(f"被检查的引用：{ref_count}    宏行：{macro_lines}    JSON 命令行：{json_lines}")
    if warnings:
        print("\n警告：")
        for w in warnings:
            print("  " + w)
    if errors:
        print(f"\n错误 {len(errors)} 条：")
        for e in errors:
            print("  " + e)
        return 1
    print("\nOK：没有发现函数引用 / 宏规则 / JSON 解析问题。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
