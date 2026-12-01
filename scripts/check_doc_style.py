#!/usr/bin/env python3
"""文档风格门禁：规则见 docs/AGENTS.md 的写作规则表。

用法：
    python3 scripts/check_doc_style.py               # 检查 DEFAULT_TARGETS
    python3 scripts/check_doc_style.py docs/*.md     # 只查列出的文件或目录
    python3 scripts/check_doc_style.py --list        # 打印实际生效的阈值
    python3 scripts/check_doc_style.py --json        # 输出 JSON

阈值是规则，不是建议。改 THRESHOLDS / LIMITS / FACTS 等于改规则，需要第二人批准。
退出码 0 = 通过；1 = 有违规。
"""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# 通用预算：每条文档先套这一份，规则原文见 docs/AGENTS.md 的写作规则表。
THRESHOLDS = {
    "cjk": 2200,        # 汉字上限。超出说明该删内容，不是该放宽阈值。
    "table_ratio": 0.25,
    "bold_per_1k": 8,
    "arrows": 3,
    "em_dash": 2,
}

# 逐文件覆盖：键是相对仓库根的路径，值是 THRESHOLDS 的子集。
# 例：{"docs/content-format.md": {"cjk": 1600}, "README.md": {"table_ratio": 0.1}}
# 放宽要写理由：规则类文档本身就是一张表，所以表格占比单独给高。
LIMITS: dict[str, dict] = {
    "comments.md": {"table_ratio": 0.40},
    # 防御规则目录页带一张路由表：改什么先读什么是清单式事实。
    "docs/defensive-patterns/README.md": {"table_ratio": 0.35},
    "docs/defensive-patterns/README.zh.md": {"table_ratio": 0.35},
    # 架构页的层、接缝、扩展点都是清单式事实，正文只做依赖方向的因果说明。
    "docs/architecture.md": {"table_ratio": 0.55},
    "docs/architecture.zh.md": {"table_ratio": 0.55},
    # 根 AGENTS.md 本身就是两张查找表：命令表与改前先读表占主体。
    "AGENTS.md": {"table_ratio": 0.75},
    # 术语表本身就是一张表：它只装清单式事实，没有需要改成句子的因果。
    "docs/terminology.md": {"table_ratio": 0.95},
    # 归属表与规则表都是清单式事实；正文已按一段一行压到最少行数。
    "docs/AGENTS.md": {"table_ratio": 0.5},
    "docs/AGENTS.zh.md": {"table_ratio": 0.5},
    # op 表加上一段一行的正文；表格仍是少数行。
    "docs/content-format.md": {"table_ratio": 0.45},
    "docs/content-format.zh.md": {"table_ratio": 0.45},
    # 六段式规则的段名用加粗承担结构，不是介词强调。
    "docs/defensive-patterns/general.md": {"bold_per_1k": 14},
    "docs/defensive-patterns/general.zh.md": {"bold_per_1k": 14},
    # 历史快照（docs/AGENTS.md：变更叙述的去处）：评审记录只增不改，不参与现行预算。
    "docs/engineering-review.md": {
        "cjk": 7200,
        "table_ratio": 0.60,
        "bold_per_1k": 18,
        "arrows": 25,
        "em_dash": 40,
    },
}

# 导入参考件：整份复制自其他仓库，不按本仓库写作规则判定。
# 它们仍受配对门禁的排除清单约束（scripts/i18n/manifest.json）。
IMPORTED = {
    "docs/i18n/terminology.md",
    "docs/i18n/style-samples.md",
    "docs/i18n/translation-prompt.md",
}

# 默认检查范围：文件或目录，不存在的只提示不报错。
DEFAULT_TARGETS = ("README.md", "AGENTS.md", "comments.md", "docs")

# 跨文件事实唯一性：事实字符串 -> 唯一允许写它的文件。留空则跳过该检查。
# 段落换行不在这里判：它归 scripts/verify-md-wrap.ts。
FACTS: dict[str, str] = {
    # 证据要求只写在根 AGENTS.md；其他页面链接它。
    "attach the commands and their output": "AGENTS.md",
    # 写作准则原件只写在 docs/AGENTS.md；评审清单与流程文件链接它。
    "One paragraph per line": "docs/AGENTS.md",
    "A green gate proves only the recorded check": "docs/AGENTS.md",
}

SKIP_DIRS = {"third_party", "vendor", "generated", "dist", "build", "out", "node_modules", ".git"}

# 装饰性措辞：出现即违规，除非能给出判据（那就改写，而不是加豁免）。
BANNED = [
    "一句话", "一页速览", "一页速记", "不要假装不存在", "诚实清单", "说得清",
    "最重要的", "核心资产", "任何时刻都成立", "落地物", "骨架", "这就是为什么",
    "众所周知", "不难发现", "值得强调的是", "总而言之", "完美地", "彻底解决",
]

NUMBER_RE = re.compile(r"\d+(?:\.\d+)?\s*%|\d+\s*个\s*(?:用例|测试|函数|类|接口)")
EVIDENCE_RE = re.compile(r"`[^`]+`|\]\(|/|python3|npm|pytest|make|bash|cargo")
CODE_SPAN = re.compile(r"`[^`]*`")
LIST_RE = re.compile(r"^\s*(?:[-*+]|\d+\.)\s")


def load(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def body_lines(text: str) -> list[str]:
    """去掉围栏代码块与空行。"""
    out, in_fence = [], False
    for line in text.splitlines():
        if line.strip().startswith("```"):
            in_fence = not in_fence
            continue
        if not in_fence and line.strip():
            out.append(line)
    return out


def cjk(text: str) -> int:
    return len(re.findall(r"[\u4e00-\u9fff]", text))


def volume(text: str) -> int:
    """汉字按字计、拉丁文按字母计，密度才可跨语言比较；用 cjk 做分母会让英文文档恒红。"""
    return cjk(text) + len(re.findall(r"[A-Za-z]", text))


def check_file(limits: dict, text: str) -> list[str]:
    lines = body_lines(text)
    bad: list[str] = []
    c, bold = cjk(text), len(re.findall(r"\*\*[^*\n]+\*\*", text))

    if c > limits["cjk"]:
        bad.append(f"字数 {c} > {limits['cjk']} 汉字：删内容，别放宽阈值")
    table = sum(1 for line in lines if line.lstrip().startswith("|")) / max(len(lines), 1)
    if table > limits["table_ratio"]:
        bad.append(f"表格占非空行 {table:.0%} > {limits['table_ratio']:.0%}：改用句子写因果")
    density = bold * 1000 / max(volume(text), 1)
    if density > limits["bold_per_1k"]:
        bad.append(f"加粗密度 {density:.1f}/千字 > {limits['bold_per_1k']}：加粗只留标题级重点")
    arrows = text.count("→")
    if arrows > limits["arrows"]:
        bad.append(f"箭头 {arrows} 个 > {limits['arrows']}：流程写成一两句，或改用编号")
    dashes = text.count("——")
    if dashes > limits["em_dash"]:
        bad.append(f"破折号 {dashes} > {limits['em_dash']}：删掉修辞性插入")

    prose = [CODE_SPAN.sub("", line) for line in text.splitlines()]
    for word in BANNED:
        for i, line in enumerate(prose, 1):
            if word in line:
                bad.append(f"禁用措辞「{word}」 行 {i}：删掉或换成判据")

    for i, line in enumerate(text.splitlines(), 1):
        if re.search(r"≤|≥|不超过|不大于|以上|以内|上限|阈值|预算", line):
            continue  # 阈值声明，不是测量值
        if NUMBER_RE.search(line) and not EVIDENCE_RE.search(line):
            bad.append(f"数字无出处 行 {i}：{line.strip()[:40]}")

    return bad


def check_facts(texts: dict[str, str]) -> list[str]:
    """跨文件事实只准一个文件写，其余改成链接（docs/AGENTS.md 的归属表）。"""
    bad = []
    emphasis = re.compile(r"[*_]")
    stripped = {n: emphasis.sub("", CODE_SPAN.sub("", t)) for n, t in texts.items()}
    for fact, owner in FACTS.items():
        hits = [n for n, t in stripped.items() if fact in t and n != owner]
        if hits:
            others = ", ".join(hits)
            bad.append(f"事实「{fact}」同时出现在 {others}：只在 {owner} 写，其余改成链接")
    return bad


def display(path: Path) -> str:
    try:
        return path.resolve().relative_to(ROOT).as_posix()
    except ValueError:
        return path.as_posix()


def expand(targets: list[str]) -> tuple[list[Path], list[str]]:
    files: list[Path] = []
    missing: list[str] = []
    for target in targets:
        p = Path(target)
        if not p.is_absolute() and not p.exists():
            p = ROOT / target
        if p.is_dir():
            files.extend(
                sorted(f for f in p.rglob("*.md") if not (SKIP_DIRS & set(f.parts)))
            )
        elif p.is_file():
            files.append(p)
        else:
            missing.append(target)
    return files, missing


def limits_for(name: str) -> dict:
    merged = dict(THRESHOLDS)
    merged.update(LIMITS.get(name, {}))
    return merged


def main(argv: list[str]) -> int:
    as_json = "--json" in argv
    args = [a for a in argv if not a.startswith("-")]

    if "--list" in argv:
        print(json.dumps({"thresholds": THRESHOLDS, "limits": LIMITS, "facts": FACTS},
                         ensure_ascii=False, indent=2))
        return 0

    targets = args or list(DEFAULT_TARGETS)
    files, missing = expand(targets)
    if missing and args:
        print(f"缺少文件或目录: {', '.join(missing)}")
        return 1
    if not files:
        print(f"没有找到可检查的文档：{', '.join(targets)}")
        return 0

    all_files = [(display(f), f) for f in files]
    skipped = [name for name, _ in all_files if name in IMPORTED]
    kept = [(name, f) for name, f in all_files if name not in IMPORTED]
    names = [name for name, _ in kept]
    texts = {name: load(f) for name, f in kept}
    failed = 0
    payload: dict[str, list[str]] = {}
    for name in names:
        bad = check_file(limits_for(name), texts[name])
        payload[name] = bad
        if as_json:
            continue
        print(f"[{'FAIL' if bad else 'ok'}] {name}")
        for item in bad:
            print(f"    - {item}")
        failed += bool(bad)

    total = len(names)
    if skipped and not as_json:
        for name in skipped:
            print(f"[skip] {name}：导入参考件，不按本仓库写作规则检查")
    if FACTS:
        extra = check_facts(texts)
        if not as_json:
            print(f"[{'FAIL' if extra else 'ok'}] 跨文件事实唯一性")
            for item in extra:
                print(f"    - {item}")
        payload["__facts__"] = extra
        failed += bool(extra)
        total += 1

    payload["__skipped__"] = skipped

    if as_json:
        print(json.dumps(payload, ensure_ascii=False, indent=2))
    print(f"\n{total - failed}/{total} 通过")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
