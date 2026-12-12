#!/usr/bin/env python3
"""Проверка plugins.json каталога MESHyou перед публикацией.

Зеркалит правила приложения (PluginCatalogValidator/PluginRules/PluginLibraries/
PluginConnectors/PluginMemoryPolicy), чтобы модератор ловил ошибки до того, как
их увидит клиент: приложение скрывает невалидную запись (SKIP), а не роняет
весь каталог.

Использование:
    python tools/check_catalog.py examples/exam-countdown/catalog/plugins.json
    python tools/check_catalog.py plugins.json --app-version 2.11.0 --strict

Коды возврата: 0 — каталог валиден (WARN допустимы), 1 — есть SKIP/BLOCK,
2 — файл не читается или не JSON.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field

API_VERSION = 1
BASE_MB = 8
MAX_MB = 1024
DEFAULT_MB = 32

ID_RE = re.compile(r"^[a-z0-9]+([.-][a-z0-9]+)+$")
SEMVER_RE = re.compile(r"^\d+\.\d+\.\d+([-+][0-9A-Za-z.-]+)?$")
HTTPS_RE = re.compile(r"^https://.+", re.IGNORECASE)
SHA256_RE = re.compile(r"^[0-9a-fA-F]{64}$")

ALLOWED_PERMISSIONS = {
    "storage",
    "data.profile.basic",
    "data.schedule.read",
    "data.homework.read",
    "data.marks.read",
    "data.attendance.read",
    "data.exams.read",
    "data.gamification.read",
    "data.portfolio.read",
    "data.meals.read",
    "ui.dashboard",
    "ui.strings",
    "ui.locale",
    "ui.theme",
    "behavior.schedule",
    "behavior.homework",
    "behavior.marks",
    "behavior.attendance",
    "notifications",
    "commands",
    "search",
    "net.weather",
    "net.currency",
    "net.holidays",
    "net.quote",
}

FORBIDDEN_PERMISSIONS = {"network", "auth", "fs", "account"}
FORBIDDEN_PREFIXES = ("auth.", "fs.", "account.")

LIBRARIES = {
    "math": 1,
    "stats": 2,
    "datetime": 1,
    "collections": 1,
    "text": 1,
    "csv": 2,
    "decimal": 3,
    "units": 1,
    "color": 1,
    "uuid": 1,
    "hash": 1,
    "template": 1,
    "encoding": 1,
}

CONNECTORS = {
    "weather.current": "net.weather",
    "currency.rates": "net.currency",
    "holidays.ru": "net.holidays",
    "quote.daily": "net.quote",
}


@dataclass
class EntryCheck:
    entry_id: str
    level: str
    reasons: list[str] = field(default_factory=list)


def version_parts(version: str) -> list[int]:
    cleaned = version.strip().lstrip("v")
    parts = [int(p) for p in re.split(r"[.\-+_]", cleaned) if p.isdigit()]
    return parts or [0]


def compare_versions(a: str, b: str) -> int:
    left, right = version_parts(a), version_parts(b)
    for index in range(max(len(left), len(right))):
        l = left[index] if index < len(left) else 0
        r = right[index] if index < len(right) else 0
        if l != r:
            return 1 if l > r else -1
    return 0


def is_forbidden_permission(permission: str) -> bool:
    return permission in FORBIDDEN_PERMISSIONS or permission.startswith(FORBIDDEN_PREFIXES)


def check_memory(recommended_mb, min_mb, libraries) -> str | None:
    recommended = DEFAULT_MB if recommended_mb is None else recommended_mb
    if recommended < BASE_MB:
        return f"рекомендуемая память {recommended} МБ меньше {BASE_MB} МБ"
    if recommended > MAX_MB:
        return f"рекомендуемая память {recommended} МБ больше {MAX_MB} МБ"

    library_min = sum(LIBRARIES.get(lib, 0) for lib in libraries)
    requested = BASE_MB if min_mb is None else min_mb
    if requested < BASE_MB:
        return f"минимальная память {requested} МБ меньше {BASE_MB} МБ"
    if requested > recommended:
        return f"минимальная память {requested} МБ больше рекомендуемой {recommended} МБ"

    effective = max(BASE_MB, requested, BASE_MB + library_min)
    if recommended < effective:
        return (
            f"рекомендуемая память {recommended} МБ меньше минимума {effective} МБ "
            f"для выбранных библиотек"
        )
    return None


def validate_entry(entry: dict, app_version: str, seen_ids: set[str]) -> EntryCheck:
    entry_id = str(entry.get("id", ""))
    name = str(entry.get("name", ""))
    version = str(entry.get("version", ""))

    def skip(reason: str) -> EntryCheck:
        return EntryCheck(entry_id or "<без id>", "SKIP", [reason])

    if not entry_id.strip() or not name.strip() or not version.strip():
        return skip("нет id/name/version")
    if not ID_RE.match(entry_id):
        return skip("id не reverse-domain")
    if not SEMVER_RE.match(version):
        return skip("version не semver")
    if entry_id in seen_ids:
        return skip("дублируется id")
    seen_ids.add(entry_id)

    download_url = str(entry.get("download_url", ""))
    if not download_url or not HTTPS_RE.match(download_url):
        return skip("download_url не HTTPS")
    icon = str(entry.get("icon") or "")
    if not icon or not HTTPS_RE.match(icon):
        return skip("icon не HTTPS")
    if not SHA256_RE.match(str(entry.get("sha256", ""))):
        return skip("sha256 не 64 hex-символа")

    permissions = [str(p) for p in entry.get("permissions") or []]
    forbidden = next((p for p in permissions if is_forbidden_permission(p)), None)
    if forbidden:
        return skip(f"запрещённое право {forbidden}")
    unknown_permissions = [p for p in permissions if p not in ALLOWED_PERMISSIONS]
    if unknown_permissions:
        return skip("неизвестные права: " + ", ".join(unknown_permissions))

    libraries = [str(lib) for lib in entry.get("libraries") or []]
    unknown_libraries = [lib for lib in libraries if lib not in LIBRARIES]
    if unknown_libraries:
        return skip("неизвестные библиотеки: " + ", ".join(unknown_libraries))

    connectors = [str(c) for c in entry.get("connectors") or []]
    unknown_connectors = [c for c in connectors if c not in CONNECTORS]
    if unknown_connectors:
        return skip("неизвестные коннекторы: " + ", ".join(unknown_connectors))
    missing = [c for c in connectors if CONNECTORS[c] not in permissions]
    if missing:
        return skip("коннектор без права: " + ", ".join(missing))

    memory_error = check_memory(
        entry.get("memory_recommended_mb"),
        entry.get("memory_min_mb"),
        libraries,
    )
    if memory_error:
        return skip(memory_error)

    reasons: list[str] = []
    api_version = entry.get("api_version", API_VERSION)
    if isinstance(api_version, int) and api_version > API_VERSION:
        return EntryCheck(entry_id, "BLOCK", [
            f"api_version={api_version} > поддерживаемого {API_VERSION}"
        ])

    min_app = entry.get("min_app_version")
    if min_app and compare_versions(app_version, str(min_app)) < 0:
        return EntryCheck(entry_id, "BLOCK", [f"нужна версия приложения {min_app}"])

    if entry.get("memory_recommended_mb") is None:
        reasons.append("нет memory_recommended_mb, принято 32 МБ")
    if not libraries and not connectors:
        reasons.append("нет libraries/connectors, принято пусто")
    if not entry.get("verified"):
        reasons.append("не проверен модератором")
    return EntryCheck(entry_id, "WARN" if reasons else "OK", reasons)


def main() -> int:
    parser = argparse.ArgumentParser(description="Проверка plugins.json каталога MESHyou")
    parser.add_argument("catalog", help="путь к plugins.json")
    parser.add_argument("--app-version", default="0.0.0", help="версия приложения для min_app_version")
    parser.add_argument("--strict", action="store_true", help="ненулевой код при WARN")
    args = parser.parse_args()

    try:
        with open(args.catalog, encoding="utf-8") as handle:
            catalog = json.load(handle)
    except OSError as error:
        print(f"не удалось прочитать {args.catalog}: {error}", file=sys.stderr)
        return 2
    except json.JSONDecodeError as error:
        print(f"{args.catalog} — не JSON: {error}", file=sys.stderr)
        return 2

    plugins = catalog.get("plugins")
    if not isinstance(plugins, list):
        print("в каталоге нет массива plugins", file=sys.stderr)
        return 2

    seen_ids: set[str] = set()
    checks = [validate_entry(entry, args.app_version, seen_ids) for entry in plugins]

    width = max((len(check.entry_id) for check in checks), default=10)
    failing = 0
    for check in checks:
        line = f"{check.entry_id.ljust(width)}  {check.level:5s}"
        if check.reasons:
            line += "  " + "; ".join(check.reasons)
        print(line)
        if check.level in {"SKIP", "BLOCK"}:
            failing += 1
        elif check.level == "WARN" and args.strict:
            failing += 1

    counts = {level: sum(1 for c in checks if c.level == level) for level in ("OK", "WARN", "BLOCK", "SKIP")}
    print(
        "\nвсего: {total} | OK: {OK} | WARN: {WARN} | BLOCK: {BLOCK} | SKIP: {SKIP}".format(
            total=len(checks), **counts
        )
    )

    if counts["BLOCK"] or counts["SKIP"]:
        print("каталог содержит записи, которые приложение скроет или заблокирует", file=sys.stderr)
        return 1
    if args.strict and counts["WARN"]:
        print("strict: есть предупреждения", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
