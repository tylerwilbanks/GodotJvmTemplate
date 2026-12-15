#!/usr/bin/env python3
"""Create a clean game starter from this checkout and its maintained overlay."""

import argparse
import os
from pathlib import Path
import re
import shlex
import shutil
import tempfile

ROOT = Path(__file__).resolve().parents[1]
OVERLAY = ROOT / "tools/project-starter/overlay"
OLD_PACKAGE = "com.minutesock.template"
OLD_NAME = "GodotJvmTemplate"
KEYWORDS = set("as break class continue do else false for fun if in interface is null object package return super this throw true try typealias typeof val var when while by catch constructor delegate dynamic field file finally get import init param property receiver set setparam where actual abstract annotation companion const crossinline data enum expect external final infix inline inner internal lateinit noinline open operator out override private protected public reified sealed suspend tailrec vararg value context record yield assert boolean byte char double extends float implements instanceof int long native new short static strictfp switch synchronized throws transient void volatile default case goto const _".split())
TEXT_SUFFIXES = {".kt", ".kts", ".xml", ".tscn", ".godot", ".cfg", ".gd", ".gdshader", ".md", ".toml", ".properties", ".yml", ".yaml", ".json", ".import", ".uid", ".sh", ".bat"}
SOURCE_TREES = (
    ".github/workflows", ".run", "gradle", "android/room-bridge/src",
    "app/assets", "app/addons/room_sqlite", "app/src/main", "library/domain/src/main",
)
ROOT_FILES = (
    ".gitattributes", ".gitignore", "AGENTS.md", "gradlew", "gradlew.bat",
    "build.gradle.kts", "settings.gradle.kts", "app/build.gradle.kts",
    "app/project.godot", "app/export_presets.cfg", "app/scene/scene_main.tscn",
    "android/room-bridge/build.gradle.kts", "library/domain/build.gradle.kts",
    "library/nav/build.gradle.kts", "library/localization/build.gradle.kts",
    "library/data/local/build.gradle.kts", "scripts/build_and_run_desktop.sh",
    "app/src/test/kotlin/com/minutesock/template/godot/nav/SceneTransitionContractTest.kt",
)
EXCLUDED = {"SceneWelcome.kt", "SceneCounter.kt", "SceneComponentCounterPanel.kt"}
ALLOWED_SUFFIXES = TEXT_SUFFIXES | {".jar", ".wav", ".mp3", ".ogg", ".png", ".svg", ".webp", ".jpg", ".ttf", ".otf", ".tres"}


def validate(name: str, package: str) -> None:
    # A project name is also the default directory/run-configuration name and a
    # localized template value. Reject control/template/path syntax rather than
    # inserting unescaped text into Kotlin, XML, Godot, or Gradle files.
    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9 _-]{0,79}", name) or name != name.strip():
        raise ValueError("Project name must start with a letter and contain only letters, digits, spaces, underscores, or hyphens (up to 80 characters).")
    parts = package.split(".")
    if len(parts) < 2 or any(not re.fullmatch(r"[a-z][a-z0-9_]*", part) or part in KEYWORDS for part in parts):
        raise ValueError("Package must have at least two lowercase identifiers, such as com.minutesock.smaq; language keywords are not allowed.")


def source_files():
    for relative in ROOT_FILES:
        yield ROOT / relative
    for tree in SOURCE_TREES:
        for path in sorted((ROOT / tree).rglob("*")):
            if path.is_file() and path.suffix in ALLOWED_SUFFIXES and path.name not in EXCLUDED:
                if path == ROOT / ".github/workflows/starter.yml":
                    continue  # Generator CI belongs only to the template repository.
                if not any(part in {"build", ".godot", ".gradle", ".idea", "jvm"} for part in path.relative_to(ROOT).parts):
                    yield path


def create_project(name: str, package: str, destination: Path) -> Path:
    validate(name, package)
    destination = destination.expanduser().absolute()
    if os.path.lexists(destination):
        raise ValueError(f"Destination already exists; nothing was changed: {destination}")
    destination = destination.resolve()
    if destination == ROOT or ROOT in destination.parents:
        raise ValueError("Choose a destination outside the template checkout.")
    if not destination.parent.is_dir():
        raise ValueError(f"Destination parent must already exist: {destination.parent}")

    old_path = OLD_PACKAGE.replace(".", "/")
    new_path = package.replace(".", "/")
    # Stage beside the destination; publish only a completely generated starter.
    with tempfile.TemporaryDirectory(prefix=".godot-starter-", dir=destination.parent) as temporary:
        staging = Path(temporary) / "project"
        staging.mkdir()
        files = {p.relative_to(ROOT): p for p in source_files()}
        files.update({p.relative_to(OVERLAY): p for p in OVERLAY.rglob("*") if p.is_file()})
        for relative, source in sorted(files.items()):
            if source.is_symlink():
                raise ValueError(f"Refusing to copy a symlink from the template: {source}")
            target = staging / str(relative).replace(old_path, new_path).replace(OLD_PACKAGE, package).replace(OLD_NAME, name)
            target.parent.mkdir(parents=True, exist_ok=True)
            if source.suffix in TEXT_SUFFIXES or source.name in {"AGENTS.md", ".gitignore", ".gitattributes", "gradlew"}:
                target.write_text(source.read_text().replace(OLD_PACKAGE, package).replace(old_path, new_path).replace(OLD_NAME, name))
                shutil.copymode(source, target)
            else:
                shutil.copy2(source, target)
        # mkdir is exclusive, including when another process creates the target
        # while generation is running. Never replace even an empty existing dir.
        destination.mkdir()
        try:
            for child in staging.iterdir():
                shutil.move(str(child), destination / child.name)
        except BaseException:
            shutil.rmtree(destination)
            raise
    return destination


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--name", required=True, help="Display and Gradle project name")
    parser.add_argument("--package", required=True, help="Lowercase Kotlin and Android package")
    parser.add_argument("--destination", type=Path, help="New directory (default: sibling named after project)")
    args = parser.parse_args()
    try:
        project = create_project(args.name, args.package, args.destination or ROOT.parent / args.name)
    except (ValueError, OSError) as error:
        parser.exit(2, f"{error}\n")
    print(f"Created {project}\nNext: cd {shlex.quote(str(project))} and run ./gradlew verifyArchitecture :app:build test :app:buildAndroid\nSee README.md for Maven Local, JDK, Android SDK, and Godot prerequisites.")


if __name__ == "__main__":
    main()
