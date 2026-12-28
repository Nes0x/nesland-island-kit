"""Generate independent app catalogs from the consuming app and its shared Kit checkout."""
from pathlib import Path
import xml.etree.ElementTree as ET

kit = Path(__file__).resolve().parents[1]


def generate(root: Path, keep_name: str = 'island_translation_keep.xml'):
    entries = {}
    for base, prefix in [(kit, 'nesland-island-kit/'), (root, '')]:
        if not (base / ('app' if base == root else 'island-cards-ui')).exists():
            raise SystemExit(f'Missing source checkout: {base}')
        for path in sorted(base.glob('*/src/main/res/values/*.xml')):
            for element in ET.parse(path).getroot().findall('string'):
                if element.get('translatable') == 'false' or list(element):
                    continue
                name = element.get('name')
                # Literal Tasker templates are wire data. They are never translated or exported as labels.
                if name and name.startswith('template_') and name.endswith('_json'):
                    continue
                if name and name not in {'app_name', 'project_url', 'island_label'}:
                    entries[name] = prefix + path.relative_to(base).as_posix()
    output = root / 'app/src/main/assets/translation_keys.txt'
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(''.join(f'{name}|{path}\n' for name, path in sorted(entries.items())), encoding='utf-8')
    keep = root / 'app/src/main/res/raw' / keep_name
    keep.parent.mkdir(parents=True, exist_ok=True)
    keep.write_text('<?xml version="1.0" encoding="utf-8"?>\n'
                    '<resources xmlns:tools="http://schemas.android.com/tools"\n'
                    '    tools:keep="' + ','.join('@string/' + key for key in sorted(entries)) + '" />\n', encoding='utf-8')
    # Explicit bundled-resource coverage, independent of whether the localized words happen
    # to equal English (e.g. product names). Missing keys use Android's English fallback.
    ns = {'android': 'http://schemas.android.com/apk/res/android'}
    locales = [item.get('{http://schemas.android.com/apk/res/android}name')
               for item in ET.parse(kit / 'island-cards-core/src/main/res/xml/island_kit_locales_config.xml').getroot().findall('locale')]
    coverage = []
    for locale in locales:
        if locale == 'en':
            continue
        parts = locale.split('-')
        qualifier = 'values-' + parts[0] + ('-r' + parts[1] if len(parts) == 2 else '')
        keys = set()
        for base in (kit, root):
            for path in base.glob(f'*/src/main/res/{qualifier}/*.xml'):
                keys.update(element.get('name') for element in ET.parse(path).getroot().findall('string'))
        coverage.extend(f'{locale}|{key}\n' for key in sorted(keys & entries.keys()))
    (root / 'app/src/main/assets/translation_coverage.txt').write_text(''.join(sorted(coverage)), encoding='utf-8')
    print(f'{len(entries)} translatable string resources')


if __name__ == '__main__':
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('app', type=Path, help='Root of the consuming Android project')
    generate(parser.parse_args().app.resolve())
