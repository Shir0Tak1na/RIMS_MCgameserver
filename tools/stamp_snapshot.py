#!/usr/bin/env python3
"""将游戏内 4 处版本/构建标记统一刷新为 <ver>+<YYYYMMDD-HHMMSS> 时间戳快照号。

用法：
  python tools/stamp_snapshot.py
  python tools/stamp_snapshot.py --version 0.9.2
  python tools/stamp_snapshot.py --ts 20261224-221030
  python tools/stamp_snapshot.py /path/to/repo
"""
import argparse
import re
import sys
from datetime import datetime
from pathlib import Path

VER_RE = re.compile(r"^\d+\.\d+\.\d+$")
TS_RE = re.compile(r"^\d{8}-\d{6}$")
META_VER_RE = re.compile(
    r'("text":\s*"v)(\d+\.\d+\.\d+)(?:\+\d{8}-\d{6}| · \d{4}-\d{2}-\d{2})( · Minecraft 26\.3\\n",)'
)


def replace_once(path: Path, pattern: re.Pattern[str], replacement, label: str) -> None:
    # 保留原始换行符（read_text 默认 universal newlines 会改写 CRLF）
    with path.open("r", encoding="utf-8", newline="") as f:
        text = f.read()
    new_text, count = pattern.subn(replacement, text)
    if count != 1:
        raise RuntimeError(f"{label} ({path}): 预期匹配 1 处，实际匹配 {count} 处")
    with path.open("w", encoding="utf-8", newline="") as f:
        f.write(new_text)


def main() -> int:
    parser = argparse.ArgumentParser(description="刷新 RIMS 数据包时间戳快照号")
    parser.add_argument(
        "root",
        nargs="?",
        default=None,
        help="仓库根目录（默认为脚本上级目录）",
    )
    parser.add_argument(
        "--version",
        dest="version",
        default=None,
        help="主版本号 X.Y.Z（默认从 pack.mcmeta 读取）",
    )
    parser.add_argument(
        "--ts",
        dest="ts",
        default=None,
        help="时间戳快照号 YYYYMMDD-HHMMSS（默认取当前本地时间）",
    )
    args = parser.parse_args()

    root = Path(args.root).resolve() if args.root else Path(__file__).resolve().parent.parent
    meta_path = root / "pack.mcmeta"
    load_path = root / "data" / "rims" / "function" / "load.mcfunction"
    help_path = root / "data" / "pubb" / "function" / "help.mcfunction"
    probe_path = root / "data" / "trace" / "function" / "probe.mcfunction"

    with meta_path.open("r", encoding="utf-8", newline="") as f:
        meta_text = f.read()

    if args.version is not None:
        version = args.version
    else:
        m = META_VER_RE.search(meta_text)
        if not m:
            print(f"ERROR: 无法从 {meta_path} 解析当前版本号", file=sys.stderr)
            return 1
        version = m.group(2)

    if not VER_RE.match(version):
        print(f"ERROR: 版本号格式非法（应为 X.Y.Z）: {version}", file=sys.stderr)
        return 1

    ts = args.ts if args.ts is not None else datetime.now().strftime("%Y%m%d-%H%M%S")
    if not TS_RE.match(ts):
        print(f"ERROR: 时间戳格式非法（应为 YYYYMMDD-HHMMSS）: {ts}", file=sys.stderr)
        return 1

    stamp = f"{version}+{ts}"
    targets = [
        (
            meta_path,
            META_VER_RE,
            rf"\g<1>{stamp}\g<3>",
            "pack.mcmeta",
        ),
        (
            load_path,
            re.compile(r"当前版本Latest,(?:\d{4}/\d{2}/\d{2},)?ver\d+\.\d+\.\d+(?:\+\d{8}-\d{6})?"),
            f"当前版本Latest,ver{stamp}",
            "rims:load",
        ),
        (
            help_path,
            re.compile(r"ver\d+\.\d+\.\d+(?:\+\d{8}-\d{6})?(?=  \|  pubb)"),
            f"ver{stamp}",
            "pubb:help",
        ),
        (
            probe_path,
            re.compile(r"构建 \d+\.\d+\.\d+\+(?:build\d+|\d{8}-\d{6})"),
            f"构建 {stamp}",
            "trace:probe",
        ),
    ]

    try:
        for path, pattern, repl, label in targets:
            replace_once(path, pattern, repl, label)
    except RuntimeError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(f"Stamped snapshot: {stamp}")
    for path, _, _, _ in targets:
        print(f"  updated: {path.relative_to(root).as_posix()}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
