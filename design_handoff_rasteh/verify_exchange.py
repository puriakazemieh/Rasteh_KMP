"""Structural check across the two working trees. Does not start either app."""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[1]
server = Path(sys.argv[1]) if len(sys.argv) > 1 else root.parent / 'Rasteh_Kotlin_Spring_Boot'
backend = server / 'src/main/kotlin/com/kazemieh/rasteh/exchange'
client = root / 'core/network/src/commonMain/kotlin/com/kazemieh/network/exchange'
common = root / 'core/common/src/commonMain/kotlin/com/kazemieh/common/exchange'


def schema(directory):
    source = (directory / 'ExchangeModels.kt').read_text(encoding='utf-8')
    chunks = re.split(r'data class (\w+)\(', source)
    return {name: dict(re.findall(r'val (\w+): ([\w<>?]+)', body))
            for name, body in zip(chunks[1::2], chunks[2::2])}


provided = schema(backend)
expected = schema(common)
# KMP supplies empty text / TOP by default. Spring also accepts omitted fields.
for field in ('reason', 'boost'):
    assert provided['AdAction'][field] == 'String?'
    assert expected['AdAction'][field] == 'String'
    provided['AdAction'][field] = 'String'
# The client sends an empty array by default. The backend also accepts older requests that omit photos.
assert provided['ListingInput']['photos'] == 'List<String>?'
assert expected['ListingInput']['photos'] == 'List<String>'
provided['ListingInput']['photos'] = 'List<String>'
assert provided == expected and len(provided) >= 14, [
    key for key in provided.keys() | expected.keys() if provided.get(key) != expected.get(key)
]
routes = set()
for line in (backend / 'ExchangeController.kt').read_text().splitlines():
    match = re.search(r'@(Request|Get|Post|Put|Patch|Delete)Mapping\("([^"]+)"\)', line)
    if match:
        verb, path = match.groups()
        if verb == 'Request':
            prefix = path
        else:
            routes.add((verb.upper(), re.sub(r'\{\w+\}', '{}', prefix + path)))
requests = (client / 'ExchangeApi.kt').read_text()
calls = {(verb.upper(), re.sub(r'\$\w+', '{}', path))
         for verb, path in re.findall(r'client\.(\w+)\("([^"]+)"', requests)}
assert len(routes) >= 19 and routes == calls, sorted(routes ^ calls)
print(f'{len(calls)} HTTP methods and paths, {len(expected)} exchange models match')
