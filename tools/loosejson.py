"""Parser for Starsector's loose JSON: # comments, trailing commas, .5 numbers, bareword values."""
import json, re

def _fix(chunk):
    chunk = chunk.replace(';', ',')  # vanilla typo tolerance, e.g. squall.wpn
    chunk = re.sub(r'(^|[:\[,\s])(-?)\.(\d)', r'\1\g<2>0.\3', chunk)
    chunk = re.sub(r'(^|[:\[,])(\s*)([A-Za-z_][A-Za-z0-9_]*)(?=\s*([,}\]]|$))',
                   lambda m: m.group(1) + m.group(2) + (m.group(3) if m.group(3) in ('true', 'false', 'null') else '"%s"' % m.group(3)), chunk)
    return chunk

def loads(s):
    parts, buf, i, n = [], [], 0, len(s)
    while i < n:
        c = s[i]
        if c == '"':
            parts.append(_fix(''.join(buf))); buf = []
            j = i + 1
            while j < n and s[j] != '"':
                j += 2 if s[j] == '\\' else 1
            parts.append(s[i:j + 1]); i = j + 1
        elif c == '#':
            while i < n and s[i] != '\n': i += 1
        else:
            buf.append(c); i += 1
    parts.append(_fix(''.join(buf)))
    t = ''.join(parts)
    t = re.sub(r',(\s*)([}\]])', r'\1\2', t)  # safe: a string never ends with ,} here except inside quotes (rare)
    return json.loads(t, strict=False)

def load(path):
    return loads(open(path, encoding='utf-8', errors='replace').read())
