"""Stage the exact main JAR from every target and describe the publish matrix."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import tomllib
from zipfile import BadZipFile, ZipFile


ROOT = Path(__file__).resolve().parent.parent


def validate_jar(path, loader, version):
    with ZipFile(path) as jar:
        bad_entry = jar.testzip()
        if bad_entry is not None:
            raise ValueError(f"{path.name}: invalid CRC for {bad_entry}")
        if loader == "fabric":
            metadata = json.loads(jar.read("fabric.mod.json"))
            versions = [metadata["version"]] if metadata["id"] == "avaritia" else []
        else:
            entry = "neoforge.mods.toml" if loader == "neoforge" else "mods.toml"
            metadata = tomllib.loads(jar.read(f"META-INF/{entry}").decode())
            versions = [mod["version"] for mod in metadata["mods"] if mod["modId"] == "avaritia"]
        if versions != [version]:
            raise ValueError(f"{path.name}: expected one avaritia version {version}, got {versions}")


def prepare(tag, artifacts, stage):
    properties = (ROOT / "gradle.properties").read_text()
    versions = re.findall(r"^mod_version=(\S+)$", properties, re.MULTILINE)
    if len(versions) != 1 or not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", versions[0]):
        raise ValueError("Expected one numeric mod_version (MAJOR.MINOR.PATCH) in gradle.properties")
    version = versions[0]
    if tag != f"v{version}":
        raise ValueError(f"Release tag {tag!r} must match v{version}")

    targets = {}
    for line in (ROOT / "gradle/targets.tsv").read_text().splitlines():
        target, game_version, *_ = line.split("\t")
        loader, _, _ = target.partition("-")
        if loader not in {"forge", "fabric", "neoforge"} or target != f"{loader}-{game_version}":
            raise ValueError(f"Invalid release target: {target!r} for Minecraft {game_version!r}")
        if target in targets:
            raise ValueError(f"Duplicate release target: {target}")
        targets[target] = (loader, game_version)

    expected = {f"{target}-jars" for target in targets}
    actual = {path.name for path in artifacts.glob("*-jars") if path.is_dir()}
    if len(expected) != len(targets) or actual != expected:
        raise ValueError(f"Expected {len(targets)} target artifacts. Missing: {sorted(expected - actual)}; extra: {sorted(actual - expected)}")

    entries = []
    for target, (loader, game_version) in sorted(targets.items()):
        filename = f"Re-Avaritia-{target}-{version}.jar"
        source = artifacts / f"{target}-jars" / filename
        validate_jar(source, loader, version)
        with source.open("rb") as jar:
            digest = hashlib.file_digest(jar, "sha256").hexdigest()
        entries.append((source, {
            "target": target,
            "loader": loader,
            "game_version": game_version,
            "filename": filename,
            "sha256": digest,
        }))

    stage.mkdir(parents=True)
    for source, entry in entries:
        shutil.copyfile(source, stage / entry["filename"])
    (stage / "SHA256SUMS.txt").write_text("".join(
        f"{entry['sha256']}  {entry['filename']}\n" for _, entry in entries
    ))
    return version, [entry for _, entry in entries]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tag")
    parser.add_argument("artifacts", type=Path)
    parser.add_argument("stage", type=Path)
    args = parser.parse_args()
    try:
        version, matrix = prepare(args.tag, args.artifacts, args.stage)
    except (OSError, KeyError, ValueError, BadZipFile) as error:
        parser.exit(1, f"Release preparation failed: {error}\n")
    print(f"version={version}")
    print(f"targets={json.dumps(matrix, separators=(',', ':'))}")


if __name__ == "__main__":
    main()
