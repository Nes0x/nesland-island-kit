"""Validate one reviewed translation bundle and prepare resource-only changes."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

from check_locales import LOCALES, formats

KIT = "Nes0x/nesland-island-kit"
APPS = {"Nes0x/Nesland", "Nes0x/TaskerIslandIntegration"}
KEY = re.compile(r"[A-Za-z0-9_]+")
SOURCE = re.compile(r"(?:app|island-[a-z-]+)/src/main/res/values/[A-Za-z0-9_.-]+\.xml")
MAX_BYTES = 8_000_000


def android_text(node: ET.Element) -> str:
    """Decode plain Android text. Fail closed for references and styled/unknown escapes."""
    if len(node):
        raise ValueError("styled resources need manual review")
    raw = node.text or ""
    if raw.lstrip().startswith(("@", "?")):
        raise ValueError("resource references need manual review")
    out = []
    quoted = False
    pending_space = False
    index = 0
    escapes = {"n": "\n", "r": "\r", "t": "\t", '"': '"', "'": "'", "\\": "\\", "@": "@", "?": "?"}
    while index < len(raw):
        char = raw[index]
        index += 1
        if char == '"':
            quoted = not quoted
            continue
        if char == "\\":
            if index >= len(raw):
                raise ValueError("unfinished Android escape")
            char = raw[index]
            index += 1
            if char == "u":
                if not re.fullmatch(r"[a-fA-F0-9]{4}", raw[index:index+4]):
                    raise ValueError("invalid Android Unicode escape")
                char = chr(int(raw[index:index+4], 16))
                index += 4
            elif char in escapes:
                char = escapes[char]
            else:
                raise ValueError("unknown Android escape")
        elif not quoted and char.isspace():
            pending_space = bool(out)
            continue
        if pending_space:
            out.append(" ")
            pending_space = False
        out.append(char)
    if quoted:
        raise ValueError("unclosed Android quotation")
    return "".join(out)


def encode_android(value: str) -> str:
    if not value.strip() or len(value) > 20000 or any(ord(c) < 32 and c not in "\n\r\t" for c in value):
        raise ValueError("empty, oversized or invalid translation")
    value = value.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
    return '"' + escape(value) + '"'


def read_bundle(path: Path) -> dict:
    if path.stat().st_size > MAX_BYTES:
        raise ValueError("bundle too large")
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("duplicate JSON field")
            result[key] = value
        return result
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique)


def index_strings(folder: Path):
    result = {}
    for path in sorted(folder.glob("*.xml")):
        for node in ET.parse(path).getroot().findall("string"):
            key = node.get("name")
            if key in result:
                raise ValueError(f"duplicate resource {key} in {folder}")
            result[key] = (path, node)
    return result


def update_xml(text: str, key: str, encoded: str, existing: bool) -> str:
    if existing:
        pattern = re.compile(r'(<string\b(?=[^>]*\bname\s*=\s*["\']' + re.escape(key) + r'["\'])[^>]*>)(.*?)(</string\s*>)', re.S)
        result, count = pattern.subn(lambda m: m[1] + encoded + m[3], text)
        if count != 1:
            raise ValueError(f"cannot safely edit {key}")
    else:
        if text.count("</resources>") != 1:
            raise ValueError("invalid resources closing tag")
        result = text.replace("</resources>", f'    <string name="{key}">{encoded}</string>\n</resources>')
    ET.fromstring(result)
    return result


def plan(bundle: dict, roots: dict[str, Path]) -> dict[Path, str]:
    if not isinstance(bundle, dict) or set(bundle) != {"schema", "app", "locale", "entries"}:
        raise ValueError("invalid bundle fields")
    if type(bundle["schema"]) is not int or bundle["schema"] != 1 or bundle["app"] not in APPS or bundle["locale"] not in LOCALES:
        raise ValueError("unsupported schema, app or locale")
    app, locale = bundle["app"], bundle["locale"]
    if not isinstance(bundle["entries"], list) or not 1 <= len(bundle["entries"]) <= 5000:
        raise ValueError("invalid number of entries")
    changes = {}
    seen = set()
    default_index = {}
    locale_index = {}
    for candidate in (KIT, app):
        for folder in roots[candidate].glob("*/src/main/res/values"):
            for key, (path, node) in index_strings(folder).items():
                if node.get("translatable") != "false" and not len(node):
                    default_index[key] = candidate, path, node
    for entry in bundle["entries"]:
        if not isinstance(entry, dict) or set(entry) != {"key", "repository", "sourcePath", "source", "baseline", "translation", "reviewRequired"}:
            raise ValueError("invalid entry fields")
        key, repo, source_path = (entry[n] for n in ("key", "repository", "sourcePath"))
        if any(not isinstance(entry[n], str) for n in ("key", "repository", "sourcePath", "source", "baseline", "translation")) or entry["reviewRequired"] is not False:
            raise ValueError("unreviewed or stale edit; reopen it in the app and save before exporting")
        if not KEY.fullmatch(key) or not SOURCE.fullmatch(source_path) or repo not in (app, KIT):
            raise ValueError("invalid resource identity")
        if key in seen:
            raise ValueError(f"duplicate entry {key}")
        seen.add(key)
        if key in {"app_name", "project_url", "island_label"} or (key.startswith("template_") and key.endswith("_json")):
            raise ValueError(f"{key}: not a user-facing resource")
        # Host overrides win exactly as the app catalog generator does.
        candidate = default_index.get(key)
        if candidate is None or candidate[0] != repo or candidate[1].relative_to(roots[repo]).as_posix() != source_path:
            raise ValueError(f"{key}: owner/path changed, review manually")
        _, default_path, default = candidate
        if android_text(default) != entry["source"]:
            raise ValueError(f"{key}: English source changed")
        if locale == "en":
            target, original = default_path, default
        else:
            folder = default_path.parent.parent / ("values-" + locale.replace("-", "-r"))
            if folder not in locale_index:
                locale_index[folder] = index_strings(folder)
            target, original = locale_index[folder].get(key, (None, None))
            if target is None:
                # A fallback from another module or host is ambiguous; reject mismatched baselines.
                target = folder / "community_translations.xml"
        current = android_text(original if original is not None else default)
        value = entry["translation"]
        if current == value:
            continue
        if current != entry["baseline"]:
            raise ValueError(f"{key}: translation changed since editing; review conflict")
        encoded = encode_android(value)
        proposed = ET.Element("string", default.attrib)
        proposed.text = ET.fromstring("<string>" + encoded + "</string>").text
        if formats(proposed) != formats(default):
            raise ValueError(f"{key}: formatting markers changed")
        # Escape as data, never permit an XML directive or arbitrary target path.
        old = changes.get(target)
        if old is None:
            old = target.read_text(encoding="utf-8") if target.exists() else '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'
        changes[target] = update_xml(old, key, encoded, original is not None)
    return changes


def git(root, *args):
    return subprocess.check_output(["git", "-C", str(root), *args], text=True).strip()


def gh(*args):
    return subprocess.check_output(["gh", *args], text=True).strip()


def approved_submission(number: int, roots: dict[str, Path], bundle_path: Path):
    """Only a merged, data-only PR in the central inbox can authorize prepared PRs."""
    pr = json.loads(gh("pr", "view", str(number), "--repo", KIT,
                       "--json", "mergedAt,mergeCommit,files,author,url"))
    files = [f["path"] for f in pr["files"]]
    if not pr["mergedAt"] or len(files) != 1 or not re.fullmatch(r"translations/contributions/[A-Za-z0-9._-]+\.json", files[0]):
        raise ValueError("expected one merged, inbox-only contribution PR")
    if bundle_path.resolve() != (roots[KIT] / files[0]).resolve():
        raise ValueError("bundle must be the merged inbox file")
    merged = pr["mergeCommit"]["oid"]
    committed = subprocess.check_output(["git", "-C", str(roots[KIT]), "show", f"{merged}:{files[0]}"])
    if committed != bundle_path.read_bytes():
        raise ValueError("bundle differs from the merged contribution")
    author = pr["author"]["login"]
    if not re.fullmatch(r"[A-Za-z0-9-]{1,39}", author):
        raise ValueError("unexpected contributor login")
    user_id = gh("api", f"users/{author}", "--jq", ".id")
    if not user_id.isdecimal():
        raise ValueError("unexpected contributor id")
    return author, user_id, pr["url"]


def prepare_prs(changes, roots, number, submission, locale):
    author, user_id, source_url = submission
    branch = f"l10n/contribution-{number}"
    # Check every target before mutating any of them.
    targets = {repo: root for repo, root in roots.items() if any(path.is_relative_to(root) for path in changes)}
    for repo, root in targets.items():
        if git(root, "status", "--porcelain") or git(root, "rev-parse", "HEAD") != git(root, "rev-parse", "origin/main"):
            raise ValueError(f"{repo}: use a clean, current main checkout")
        remote = git(root, "remote", "get-url", "origin")
        if remote.rstrip("/").removesuffix(".git") != f"https://github.com/{repo}":
            raise ValueError(f"{repo}: unexpected origin")
    for repo, root in targets.items():
        git(root, "switch", "-c", branch)
        local_paths = []
        for path, value in changes.items():
            if path.is_relative_to(root):
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(value, encoding="utf-8")
                local_paths.append(str(path.relative_to(root)))
        git(root, "add", "--", *local_paths)
        title = f"fix(i18n): apply {locale} community translations"
        attribution = f"Co-authored-by: {author} <{user_id}+{author}@users.noreply.github.com>"
        git(root, "commit", "-m", title, "-m", f"Contribution: {source_url}\n\n{attribution}")
        git(root, "push", "-u", "origin", branch)
        body = f"Reviewed translation contribution by @{author}: {source_url}\n\n## Release notes\n\n### Improvements\n- Refined {locale} translations.\n"
        print(gh("pr", "create", "--repo", repo, "--base", "main", "--head", branch,
                 "--draft", "--title", title, "--body", body))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bundle", type=Path)
    parser.add_argument("--nesland", required=True, type=Path)
    parser.add_argument("--tasker", required=True, type=Path)
    parser.add_argument("--kit", required=True, type=Path)
    parser.add_argument("--apply", action="store_true", help="Write verified resource changes to clean checkouts; otherwise print a dry run")
    parser.add_argument("--open-prs", type=int, metavar="MERGED_INBOX_PR", help="Maintainer only: create draft PRs from an approved, merged inbox submission using existing gh authentication")
    args = parser.parse_args()
    roots = {KIT: args.kit.resolve(), "Nes0x/Nesland": args.nesland.resolve(), "Nes0x/TaskerIslandIntegration": args.tasker.resolve()}
    try:
        if args.open_prs and args.apply:
            raise ValueError("choose either local apply or draft PR creation")
        if args.apply and any(git(root, "status", "--porcelain") for root in roots.values()):
            raise ValueError("use clean checkouts for applying changes")
        bundle = read_bundle(args.bundle)
        if args.open_prs:
            for root in roots.values():
                git(root, "fetch", "origin", "main")
                if git(root, "status", "--porcelain") or git(root, "rev-parse", "HEAD") != git(root, "rev-parse", "origin/main"):
                    raise ValueError("all checkouts must be clean and up to date")
            submission = approved_submission(args.open_prs, roots, args.bundle)
        changes = plan(bundle, roots)
        if args.open_prs:
            prepare_prs(changes, roots, args.open_prs, submission, bundle["locale"])
            return 0
        for path, value in sorted(changes.items()):
            root = next(r for r in roots.values() if path.is_relative_to(r))
            print(f"{next(k for k, r in roots.items() if r == root)}: {path.relative_to(root)}")
            if args.apply:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(value, encoding="utf-8")
        print(f"{len(changes)} resource file(s); {'applied locally' if args.apply else 'dry run'}")
    except (ValueError, KeyError, TypeError, OSError, subprocess.CalledProcessError, ET.ParseError) as exc:
        print(f"Contribution rejected: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
