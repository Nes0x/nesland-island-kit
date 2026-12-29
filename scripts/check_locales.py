"""Check Android string identities, formatting, coverage and consumer catalogs."""
from collections import Counter
import argparse
from pathlib import Path
import re
import xml.etree.ElementTree as ET

KIT = Path(__file__).resolve().parents[1]
FLAGS = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(<]*\d*(?:\.\d+)?([tT][a-zA-Z]|[bBhHsScCdoxXeEfgGaA])")
LOCALES = [e.get("{http://schemas.android.com/apk/res/android}name")
           for e in ET.parse(KIT / "island-cards-core/src/main/res/xml/island_kit_locales_config.xml").getroot()]


def read_strings(folder, kind="string"):
    result = {}
    for path in folder.glob("*.xml"):
        for node in ET.parse(path).getroot().findall(kind):
            name = node.attrib["name"]
            if name in result:
                raise ValueError(f"{path}: duplicate {name}")
            result[name] = node
    return result


def formats(node):
    if node.get("formatted") == "false":
        return Counter()
    text = "".join(node.itertext()).replace("%%", "")
    return Counter((pos or str(i), kind) for i, (pos, kind) in enumerate(FLAGS.findall(text), 1))


def check(res):
    default = read_strings(res / "values")
    if not default:
        return
    # Match the translation catalog's exclusion of literal Tasker payloads.
    localizable = {key for key, node in default.items() if node.get("translatable") != "false"
                   and not (key.startswith("template_") and key.endswith("_json"))}
    plurals = read_strings(res / "values", "plurals")
    missing_pl = localizable - read_strings(res / "values-pl").keys()
    if missing_pl:
        print(f"{res}: PL fallback {len(missing_pl)}", sorted(missing_pl)[:10])
    covered = []
    for tag in LOCALES[1:]:
        lang = "values-" + tag.replace("-", "-r")
        strings = read_strings(res / lang)
        for key, value in strings.items():
            if key not in default:
                raise ValueError(f"{res}/{lang}: obsolete {key}")
            if default[key].get("formatted") != "false" and formats(value) != formats(default[key]):
                raise ValueError(f"{res}/{lang}: check placeholders for {key}")
        counts = read_strings(res / lang, "plurals")
        for key, value in counts.items():
            if key not in plurals:
                raise ValueError(f"{res}/{lang}: obsolete plural {key}")
            quantities = [item.attrib["quantity"] for item in value.findall("item")]
            if "other" not in quantities or len(set(quantities)) != len(quantities):
                raise ValueError(f"{res}/{lang}: check quantities for {key}")
            expected = formats(plurals[key].find("item[@quantity='other']"))
            if any(formats(item) != expected for item in value.findall("item")):
                raise ValueError(f"{res}/{lang}: check plural placeholders for {key}")
        covered.append((tag, len(localizable & strings.keys()) + len(counts), len(localizable) + len(plurals)))
    return covered


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("app", type=Path, nargs="?")
    args = parser.parse_args()
    roots = [KIT]
    if args.app:
        roots.append(args.app.resolve())
    for root in roots:
        for folder in sorted(root.glob("*/src/main/res")):
            coverage = check(folder)
            if coverage:
                print(f"{root.name}/{folder.parents[2].name}: checked {len(coverage)+1} locales")
                for tag, count, total in coverage:
                    if count < total:
                        print(f"  {tag}: {count}/{total} strings and plurals")


if __name__ == "__main__":
    main()
