"""Flags Java constructs that Starsector's script compiler (Janino 2.5.x) may reject:
generics, enums, annotations, lambdas, method references, diamond, var.
String literals and comments are ignored. Usage: python3 dev/janino_lint.py <dir>..."""
import os
import re
import sys

PATTERNS = [
    (r"@[A-Z]\w*", "annotation"), (r"\benum\b", "enum"), (r"->", "lambda"), (r"::", "method reference"),
    (r"\b[A-Z]\w*<[A-Z?][\w<>, ?]*>", "generic type"), (r"<>", "diamond"), (r"\bvar\s+\w+\s*=", "var"),
]

def strip(src):
    src = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group().count("\n"), src, flags=re.S)
    src = re.sub(r"//[^\n]*", "", src)
    src = re.sub(r'"(?:\\.|[^"\\])*"', '""', src)
    return re.sub(r"'(?:\\.|[^'\\])'", "''", src)

bad = 0
for root in sys.argv[1:]:
    for dirpath, _, files in os.walk(root):
        for name in files:
            if not name.endswith(".java"):
                continue
            path = os.path.join(dirpath, name)
            for n, line in enumerate(strip(open(path, encoding="utf-8").read()).split("\n"), 1):
                for pat, what in PATTERNS:
                    if re.search(pat, line):
                        print(f"  {path}:{n}: {what}: {line.strip()}")
                        bad += 1
sys.exit(1 if bad else 0)
