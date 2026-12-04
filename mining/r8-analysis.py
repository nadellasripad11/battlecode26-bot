#!/usr/bin/env python3
"""Miner round 8: stack set (M32+M43+M45+M46+M47, ts 1252+1255) vs M32 set (ts 0827).
Reads results-boss.csv (headerless, dedup, exclude any line containing BOGUS)
and CurveDump files (step 25). Writes compact numeric summaries to stdout only;
the caller writes them into mining/r8-summary.md. Never paste raw tables into chat.
"""
import os, re, sys
from collections import Counter, defaultdict

SC = os.path.expanduser('~/workspace/battlecode26-scaffold')

def load_results():
    rows = []
    seen = set()
    for line in open(f'{SC}/results-boss.csv'):
        line = line.strip()
        if not line or 'BOGUS' in line:
            continue
        parts = line.split(',')
        if len(parts) < 6:
            continue
        key = line
        if key in seen:
            continue
        seen.add(key)
        rows.append(parts)
    return rows

def outcome_map(rows, prefixes):
    """(opponent, map, side) -> (winner, rounds) for rows whose ts starts with a prefix."""
    m = {}
    for r in rows:
        if any(r[0].startswith(p) for p in prefixes):
            m[(r[1], r[2], r[3])] = (r[4], int(r[5]))
    return m

def parse_curve(path):
    """Return (header dict, {round: {col: val}})."""
    hdr = {}
    data = {}
    with open(path) as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            if line.startswith('#'):
                for kv in re.findall(r'(\w+)=([^\s]+)', line):
                    hdr[kv[0]] = kv[1]
                continue
            if line.startswith('round,'):
                cols = line.split(',')
                continue
            vals = line.split(',')
            d = dict(zip(cols, vals))
            data[int(d['round'])] = d
    return hdr, data

def boss_side(hdr):
    return 'A' if hdr.get('teamA') == 'bossbot' else 'B'

def main():
    rows = load_results()
    stack = outcome_map(rows, ['20261204-1252', '20261204-1255'])
    m32 = outcome_map(rows, ['20261204-08'])
    print(f'stack games: {len(stack)}  m32 games: {len(m32)}')

    # --- r125 predictor on the stack set ---
    buckets = defaultdict(lambda: [0, 0])  # babies@r125 bucket -> [wins, games]
    missing = []
    cdir = f'{SC}/mining/r8-stack100/curves'
    for fn in sorted(os.listdir(cdir)):
        if not fn.endswith('.txt'):
            continue
        hdr, data = parse_curve(os.path.join(cdir, fn))
        # opponent/map/side from filename: X-vs-Y-on-Map-ab.bc26
        m = re.match(r'(.+)-vs-(.+)-on-(.+)-(ab|ba)\.txt', fn)
        if not m:
            continue
        x, y, mp, side = m.groups()
        opp = y if x == 'bossbot' else x
        key = (opp, mp, 'A' if side == 'ab' else 'B')
        if key not in stack:
            missing.append((fn, key))
            continue
        bs = boss_side(hdr)
        bcol = 'babiesA' if bs == 'A' else 'babiesB'
        r125 = data.get(125)
        if r125 is None:
            continue
        b = int(float(r125[bcol]))
        bucket = '<=15' if b <= 15 else ('=16' if b == 16 else '>=17')
        won = stack[key][0] == 'bossbot'
        buckets[bucket][0] += int(won)
        buckets[bucket][1] += 1
    print('r125 predictor (stack set, CurveDump babies):')
    for k in ['<=15', '=16', '>=17']:
        w, n = buckets[k]
        print(f'  babies@r125 {k}: {w}/{n} wins')
    print('unmatched curve files:', len(missing), missing[:5])

    # --- key-game diffs: stack vs m32 ---
    keys = [
        ('finalsbot', 'DefaultLarge', 'A', 'finalsbot Large ab'),
        ('benchbot', 'DefaultLarge', 'A', 'benchbot Large ab'),
        ('benchbot', 'ZeroDay', 'B', 'benchbot ZeroDay ba'),
        ('lectureplayer', 'DefaultSmall', 'B', 'lecture Small ba'),
        ('benchbot', 'ZeroDay', 'A', 'benchbot ZeroDay ab (GAIN)'),
    ]
    print('\nkey-game outcomes stack vs m32:')
    for opp, mp, side, label in keys:
        s = stack.get((opp, mp, side))
        m = m32.get((opp, mp, side))
        print(f'  {label}: stack={s} m32={m}')

    # --- curve numbers for key games (stack curves; m32 curves if present) ---
    m32cdir = f'{SC}/mining/r7-final100/curves'
    print('\nm32 curves dir exists:', os.path.isdir(m32cdir))
    if os.path.isdir(m32cdir):
        print('m32 curve files:', len(os.listdir(m32cdir)))

    def summ(cdir, fn):
        p = os.path.join(cdir, fn)
        if not os.path.exists(p):
            return None
        hdr, data = parse_curve(p)
        bs = boss_side(hdr)
        b, e = ('A', 'B') if bs == 'A' else ('B', 'A')
        def at(r, col):
            d = data.get(r)
            return None if d is None else d[col]
        out = {}
        for r in (125, 200):
            out[f'babies@{r}'] = at(r, f'babies{b}')
            out[f'ebabi@{r}'] = at(r, f'babies{e}')
            out[f'trans@{r}'] = at(r, f'trans{b}')
            out[f'etrans@{r}'] = at(r, f'trans{e}')
            out[f'bank@{r}'] = at(r, f'kings{b}')
        out['rounds'] = hdr.get('rounds')
        return out

    print('\nkey-game curve numbers (stack):')
    for fn in ['bossbot-vs-finalsbot-on-DefaultLarge-ab.txt',
               'bossbot-vs-benchbot-on-DefaultLarge-ab.txt',
               'benchbot-vs-bossbot-on-ZeroDay-ba.txt',
               'lectureplayer-vs-bossbot-on-DefaultSmall-ba.txt',
               'bossbot-vs-benchbot-on-ZeroDay-ab.txt']:
        print(' ', fn, summ(cdir, fn))

if __name__ == '__main__':
    main()
