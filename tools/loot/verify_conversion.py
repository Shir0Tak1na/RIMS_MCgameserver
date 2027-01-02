#!/usr/bin/env python3
"""Regenerate the PUBB loot pools from the frozen legacy offers and check the recorded totals.

The conversion is only trustworthy if it can be repeated from a known tree. This script takes the
`loot_source/pubb` subtree of the frozen datapack (`main`, the only branch that carries it), runs
`convert_legacy_offers.py` on it and compares the result with the numbers the documentation records.
Nothing is committed: a mismatch is a documentation or converter regression, and the exit code says
which.

Usage:
    python tools/loot/verify_conversion.py            # source from git main
    python tools/loot/verify_conversion.py --source <loot_source/pubb/offers>
"""
import argparse
import glob
import json
import os
import subprocess
import sys
import tarfile
import tempfile

# The numbers docs/architecture/LOOT_AUTHORING_V2.md records, re-verified 2027-01-02.
EXPECTED = {
    'pools': 40,          # 35 legacy category pools + 4 tier pools + 1 draw pool
    'entries': 1465,
    'modifier_instances': 3203,
    'unmapped_total': 17,
    'unmapped': {
        'minecraft:set_attributes': 12,
        'set_attributes': 4,
        'toggle_tooltips': 1,
    },
    'tag_misses': 0,
}


def extract_source(repo, target):
    """Writes the frozen loot_source/pubb tree of branch main under target, and returns its offers dir."""
    archive = subprocess.run(
        ['git', '-C', repo, 'archive', 'main', 'loot_source/pubb'],
        check=True, capture_output=True,
    )
    tar_path = os.path.join(target, 'loot_source.tar')
    with open(tar_path, 'wb') as handle:
        handle.write(archive.stdout)
    with tarfile.open(tar_path) as tar:
        tar.extractall(target)
    return os.path.join(target, 'loot_source', 'pubb', 'offers')


def count_pools(out_dir):
    """Every generated pool file; the conversion report is not a pool."""
    files = glob.glob(os.path.join(out_dir, '**', '*.json'), recursive=True)
    return [path for path in files if os.path.basename(path) != 'conversion-report.json']


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repo', default=os.path.dirname(os.path.dirname(os.path.dirname(
        os.path.abspath(__file__)))))
    parser.add_argument('--source', default=None,
        help='loot_source/pubb/offers to read; default extracts it from git main')
    parser.add_argument('--keep', action='store_true', help='keep the generated tree and print its path')
    args = parser.parse_args()

    work = tempfile.mkdtemp(prefix='rims-loot-verify-')
    source = args.source or extract_source(args.repo, work)
    out_dir = os.path.join(work, 'out')
    converter = os.path.join(args.repo, 'tools', 'loot', 'convert_legacy_offers.py')
    print('source :', source)
    print('output :', out_dir)
    result = subprocess.run([sys.executable, converter, '--source', source, '--out', out_dir],
                            check=True, capture_output=True, text=True)
    for line in result.stdout.strip().splitlines():
        print('convert:', line)

    report = json.load(open(os.path.join(out_dir, 'conversion-report.json'), encoding='utf-8'))
    stats = report['stats']
    pools = count_pools(out_dir)
    modifier_instances = sum(stats.get(key, 0) for key in
                             ('enchant_randomly', 'set_damage', 'set_enchantments',
                              'set_components_lore', 'count'))
    unmapped = dict(report['unmapped'])
    actual = {
        'pools': len(pools),
        'entries': report.get('entries', 0),
        'modifier_instances': modifier_instances,
        'unmapped_total': sum(unmapped.values()),
        'unmapped': unmapped,
        'tag_misses': sum(report['tag_misses'].values()),
    }

    failures = []
    for key, expected in EXPECTED.items():
        if actual[key] != expected:
            failures.append('%s: expected %r, got %r' % (key, expected, actual[key]))
    print('actual :', json.dumps({k: v for k, v in actual.items() if k != 'unmapped'},
                                 ensure_ascii=False))
    print('unmapped:', json.dumps(unmapped, ensure_ascii=False))
    if args.keep:
        print('kept   :', work)
    if failures:
        print('FAIL:')
        for failure in failures:
            print('  -', failure)
        return 1
    print('PASS: the frozen legacy offers still convert to the documented totals')
    return 0


if __name__ == '__main__':
    sys.exit(main())
