"""Builds the counterplay page: parses lab matrix summaries and the gate summary, injects them into the template."""
import json
import re
import sys

root, template, out = sys.argv[1], sys.argv[2], sys.argv[3]


def matrix(path):
    lines = open(path).read().splitlines()
    start = next(i for i, l in enumerate(lines) if l.startswith('| Row \\ Col'))
    cols = [c.strip() for c in lines[start].split('|')[2:-4]]
    rows = []
    for l in lines[start + 2:]:
        if not l.startswith('|'):
            break
        cells = [c.strip() for c in l.split('|')[1:-1]]
        rows.append([float(c.rstrip('*')) for c in cells[1:1 + len(cols)]])
    eq = []
    for l in lines:
        m = re.match(r"- `([^`]+)` \(([^)]+)\): ([\d.]+)%", l)
        if m:
            eq.append({'plan': m[1], 'name': m[2], 'weight': float(m[3]) / 100})
    header = next(l for l in lines if l.startswith('engine'))
    return {'plans': cols, 'share': rows, 'equilibrium': eq, 'header': header}


def gate(path):
    text = open(path).read()
    checks = re.findall(r"^\| ([^|]+) \| ([^|]+) \| (yes|\*\*no\*\*) \|$", text, re.M)
    sweep = re.findall(r"^\| (\w+)=(\w+) \| ([\d.]+) \|$", text, re.M)
    return {'checks': [{'check': c, 'result': r.strip(), 'pass': p == 'yes'} for c, r, p in checks],
            'sweep': [{'control': c, 'value': v, 'share': float(s)} for c, v, s in sweep]}


data = {
    'plan': matrix(f'{root}/matrix/summary.md'),
    'focus': matrix(f'{root}/matrix-focus/summary.md'),
    'gate': gate(sys.argv[4]),
}
page = open(template).read().replace('/*DATA*/null', json.dumps(data))
open(out, 'w').write(page)
p = data['plan']
for name, s in zip(p['plans'], p['share']):
    print(name, 'min', min(s), 'mean', round(sum(s) / len(s), 3))
print(p['equilibrium'], data['focus']['equilibrium'])
