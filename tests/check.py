#!/usr/bin/env python3
"""스캐너 자기검증. 실행: python tests/check.py

규칙을 추가하면 vulnerable/ 와 safe/ 에 픽스처를 넣고 EXPECTED 에 건수를 적는다.
"""
import os
import re
import sys
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "skills", "review", "scripts"))
import scan  # noqa: E402

FIXTURES = os.path.join(HERE, "fixtures")
FAKE_SECRET = "test1234"

# vulnerable/ 에서 규칙별로 나와야 하는 정확한 후보 수
EXPECTED = {
    "SQL-STRING-CONCAT": 3,
    "SQL-MYBATIS-ANNOTATION": 1,
    "SQL-MYBATIS-DOLLAR": 1,
    "SQL-IBATIS-DOLLAR": 1,
    "CODE-SCRIPT-EVAL": 1,
    "PATH-FILE-OPEN": 3,
    "CMD-EXEC": 1,
    "UPLOAD-SAVE": 1,
    "REDIRECT-OPEN": 1,
    "XXE-PARSER": 1,
    "XPATH-CONCAT": 1,
    "LDAP-CONCAT": 1,
    "SSRF-URL": 1,
    "HEADER-SPLIT": 2,
    "FORMAT-STRING": 1,
    "PERM-WORLD": 1,
    "CRYPTO-WEAK-ALGO": 3,
    "KEY-SHORT": 1,
    "HARDCODED-SECRET": 3,
    "HARDCODED-PROPERTIES": 1,
    "HARDCODED-XML": 1,
    "RANDOM-WEAK": 1,
    "TLS-TRUST-ALL": 1,
    "COOKIE-PERSIST": 1,
    "COMMENT-SECRET": 1,
    "HASH-NO-SALT": 1,
    "CSRF-DISABLED": 1,
    "ERR-STACKTRACE": 1,
    "ERR-EMPTY-CATCH": 1,
    "DESER-UNTRUSTED": 1,
    "DEBUG-CODE": 1,
    "DNS-DECISION": 1,
}

# safe/ 에서 가드 때문에 '가드 확인 필요'로 빠져야 하는 (파일, 규칙)
EXPECTED_GUARDED = {
    ("FileController.java", "PATH-FILE-OPEN"),
    ("PasswordService.java", "HASH-NO-SALT"),
    ("XmlService.java", "XXE-PARSER"),
    ("XmlService.java", "DESER-UNTRUSTED"),
}


def main():
    rules = scan.load_rules()
    rule_ids = [r["id"] for r in rules]
    assert len(rule_ids) == len(set(rule_ids)), "규칙 ID 중복"
    assert set(rule_ids) == set(EXPECTED), "픽스처 없는 규칙: {}".format(set(rule_ids) ^ set(EXPECTED))
    for r in rules:
        ref = os.path.join(os.path.dirname(scan.RULES_PATH), r["ref"])
        heading = re.compile(r"^## " + re.escape(r["id"]) + r"\r?$", re.M)
        assert heading.search(scan.read_text(ref)), "{} 절 없음: {}".format(r["id"], r["ref"])

    findings, guarded = scan.scan(os.path.join(FIXTURES, "vulnerable"), rules)
    got = Counter(rule["id"] for _, _, rule, _ in findings)
    diff = {k: (got.get(k, 0), v) for k, v in EXPECTED.items() if got.get(k, 0) != v}
    assert not diff, "vulnerable 건수 불일치 (실제, 기대): {}".format(diff)
    assert guarded == [], "vulnerable 에 가드가 있으면 안 됨: {}".format(guarded)
    leaked = [(os.path.basename(p), n, r["id"]) for p, n, r, line in findings if FAKE_SECRET in line]
    assert not leaked, "mask 규칙인데 비밀값이 출력됨: {}".format(leaked)

    findings, guarded = scan.scan(os.path.join(FIXTURES, "safe"), rules)
    assert findings == [], "safe 오탐: {}".format([(os.path.basename(p), n, r["id"]) for p, n, r, _ in findings])
    got_guarded = {(os.path.basename(p), r["id"]) for p, r, _, _ in guarded}
    assert got_guarded == EXPECTED_GUARDED, got_guarded

    print("OK: 규칙 {}개, vulnerable 후보 {}건, safe 오탐 0건, 가드 분류 {}건".format(
        len(rules), sum(EXPECTED.values()), len(EXPECTED_GUARDED)))


if __name__ == "__main__":
    main()
