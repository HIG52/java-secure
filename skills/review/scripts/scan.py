#!/usr/bin/env python3
"""Java 보안약점 후보 스캐너.

규칙은 ../rules.json 한 곳에서 읽는다. 출력은 '후보'다.
확정은 SKILL.md 절차대로 문맥(데이터 출처, 가드)을 보고 한다.

사용법: python scan.py <프로젝트 또는 파일 경로>
"""
import fnmatch
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
RULES_PATH = os.path.join(HERE, "..", "rules.json")
SKIP_DIRS = {".git", ".svn", "target", "build", "bin", "out", "node_modules", ".gradle", ".idea", ".settings"}

# mask 규칙(하드코드된 비밀번호 등)은 값을 가려서 출력한다. 리포트·대화에 실제 비밀값이 남지 않게 한다.
QUOTED = re.compile(r'"([^"]*)"')
ASSIGNED = re.compile(r"([=:]\s*)[^\s\"';,)]+")
KEY_NAME = re.compile(r"(?i)password|passwd|pwd")


def load_rules(path=RULES_PATH):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def read_text(path):
    # 국내 레거시 Java 프로젝트는 CP949(EUC-KR) 소스가 흔하다.
    with open(path, "rb") as f:
        raw = f.read()
    for enc in ("utf-8", "cp949"):
        try:
            return raw.decode(enc)
        except UnicodeDecodeError:
            pass
    return raw.decode("utf-8", "replace")


def iter_files(root):
    if os.path.isfile(root):
        yield root
        return
    for d, dirs, files in os.walk(root):
        dirs[:] = [x for x in dirs if x not in SKIP_DIRS]
        for name in files:
            yield os.path.join(d, name)


def mask_line(line):
    # 따옴표가 있으면 문자열 값만 가린다(속성 이름 "password"는 남김). 없으면(properties, 주석) = 또는 : 뒤 값을 가린다.
    if '"' in line:
        return QUOTED.sub(lambda m: m.group(0) if KEY_NAME.fullmatch(m.group(1)) else '"****"', line)
    return ASSIGNED.sub(r"\1****", line)


def scan_file(text, rule):
    """규칙 하나를 파일 내용에 적용해 (줄 번호, 줄 내용) 목록을 돌려준다."""
    if "file_must_contain" in rule and not re.search(rule["file_must_contain"], text):
        return []
    pattern = re.compile(rule["pattern"])
    lines = text.split("\n")
    if rule.get("multiline"):
        # 여러 줄에 걸친 패턴(줄바꿈된 SQL 연결, 빈 catch)은 전체 텍스트에서 찾고 시작 줄을 보고한다.
        numbers = []
        for m in pattern.finditer(text):
            no = text.count("\n", 0, m.start()) + 1
            if no not in numbers:
                numbers.append(no)
    else:
        numbers = [no for no, line in enumerate(lines, 1) if pattern.search(line)]
    hits = []
    for no in numbers:
        line = lines[no - 1].strip()
        hits.append((no, mask_line(line) if rule.get("mask") else line))
    return hits


def scan(root, rules):
    """findings: (경로, 줄, 규칙, 줄 내용). guarded: (경로, 규칙, 가드 토큰, 후보 수)."""
    findings, guarded = [], []
    for path in iter_files(root):
        name = os.path.basename(path).lower()
        rules_here = [r for r in rules if fnmatch.fnmatch(name, r["glob"])]
        if not rules_here:
            continue
        text = read_text(path)
        for rule in rules_here:
            hits = scan_file(text, rule)
            if not hits:
                continue
            # shortcut: 가드는 파일 단위로 본다(같은 파일 어디에든 있으면 가드 있음), 판정 단계에서 메서드 단위로 확인.
            guard = next((g for g in rule.get("guards", []) if g in text), None)
            if guard:
                guarded.append((path, rule, guard, len(hits)))
            else:
                findings.extend((path, no, rule, line) for no, line in hits)
    return findings, guarded


def main(argv):
    if len(argv) != 2 or not os.path.exists(argv[1]):
        print("사용법: python scan.py <프로젝트 또는 파일 경로>", file=sys.stderr)
        return 2
    sys.stdout.reconfigure(errors="replace")
    findings, guarded = scan(argv[1], load_rules())
    for path, no, rule, line in findings:
        print("{}:{}: {} ({}) | {}".format(path, no, rule["id"], rule["guide"], line[:160]))
    for path, rule, guard, count in guarded:
        print("{}: {} 후보 {}건, 가드 `{}` 있음. 가드가 그 경로에 실제로 적용되는지 확인".format(
            path, rule["id"], count, guard))
    print("후보 {}건, 가드 확인 필요 파일 {}개".format(len(findings), len(guarded)), file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
