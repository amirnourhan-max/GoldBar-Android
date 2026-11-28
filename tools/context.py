#!/usr/bin/env python3
"""Print a bounded maintenance map, never source bodies or binary contents."""
import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TOPICS = json.loads((ROOT / 'tools/context-map.json').read_text())
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('topic', nargs='?', choices=sorted(TOPICS))
parser.add_argument('--symbols', action='store_true', help='List top-level Kotlin declarations')
parser.add_argument('--check', action='store_true', help='Validate all mapped paths and related topics')
args = parser.parse_args()

if args.check:
    errors = []
    for name, topic in TOPICS.items():
        for relative in topic['files']:
            path = (ROOT / relative).resolve()
            if not path.is_relative_to(ROOT) or not path.is_file():
                errors.append(f'{name}: invalid path {relative}')
        for related in topic['related']:
            if related not in TOPICS:
                errors.append(f'{name}: unknown topic {related}')
    print('\n'.join(errors) if errors else f'OK: {len(TOPICS)} topics, all paths and references valid')
    raise SystemExit(bool(errors))

if not args.topic:
    print('Topics: ' + ', '.join(sorted(TOPICS)))
    print('Usage: python3 tools/context.py cache [--symbols]')
    raise SystemExit(0)

topic = TOPICS[args.topic]
print(f'Topic: {args.topic}')
# Only unindented declarations; excludes imports, function bodies and local variables.
declaration = re.compile(r'^(?:@Composable\s+)?(?:(?:private|internal|public|data|sealed|enum|open|abstract|suspend)\s+)*(?:fun|class|object|interface|typealias)\s+(\w+)')
for relative in topic['files']:
    path = ROOT / relative
    print(f'  {relative} ({path.stat().st_size:,} bytes)')
    if args.symbols and path.suffix == '.kt':
        for number, line in enumerate(path.read_text().splitlines(), 1):
            match = declaration.match(line)
            if match:
                print(f'    {number}: {match.group(1)}')
print('Checks:')
for command in topic['checks']:
    print('  ' + command)
if topic['related']:
    print('Expand only if needed: ' + ', '.join(topic['related']))
