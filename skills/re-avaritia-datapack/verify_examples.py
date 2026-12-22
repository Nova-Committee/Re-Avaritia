"""Check this skill's local Markdown links and example JSON without Minecraft."""

import json
import re
from pathlib import Path
from urllib.parse import unquote, urlsplit

SKILL = Path(__file__).resolve().parent
REPO = SKILL.parents[1]
EXAMPLES = SKILL / "examples"
PACKS = {
    "1.20.1": 15,
    "1.21.1": 48,
    "1.21.11": [94, 1],
    "26.1.2": [101, 1],
    "26.3-neoforge": [121, 0],
    "26.4-neoforge": [129, 0],
    "26.3-fabric": [121, 0],
    "26.4-fabric": [129, 0],
}
FENCE = re.compile(r"^```([^\n]*)\n(.*?)^```[ \t]*$", re.MULTILINE | re.DOTALL)
LINK = re.compile(r"(?<!!)\[[^\]\n]+\]\(([^\s)]+)\)")


def unique_object(pairs):
    value = {}
    for key, item in pairs:
        if key in value:
            raise ValueError(f"duplicate JSON key {key!r}")
        value[key] = item
    return value


def invalid_constant(value):
    raise ValueError(f"invalid JSON constant {value}")


def parse_json(text):
    return json.loads(text, object_pairs_hook=unique_object, parse_constant=invalid_constant)


def require(condition, location, message):
    if not condition:
        raise ValueError(f"{location.relative_to(REPO)}: {message}")


def check_link(source, destination):
    link = urlsplit(destination)
    if link.scheme or link.netloc:
        return False
    target = (source.parent / unquote(link.path)).resolve() if link.path else source
    require(target.is_relative_to(REPO) and target.exists(), source, f"invalid link {destination}")
    if not link.fragment:
        return True
    fragment = unquote(link.fragment)
    require(target.is_file(), source, f"anchor target is not a file: {destination}")
    text = target.read_text(encoding="utf-8")
    line = re.fullmatch(r"L([1-9]\d*)", fragment)
    if line:
        valid = int(line[1]) <= len(text.splitlines())
    else:
        headings = re.findall(r"^#{1,6} +(.+?) *#*$", FENCE.sub("", text), re.MULTILINE)
        slugs = [re.sub(r"[^\w -]", "", title.lower()).replace(" ", "-") for title in headings]
        valid = target.suffix == ".md" and fragment in slugs
    require(valid, source, f"invalid anchor {destination}")
    return True


def check_markdown(source):
    text = source.read_text(encoding="utf-8")
    snippets = [body for language, body in FENCE.findall(text) if language.strip() == "json"]
    text = FENCE.sub("", text)
    snippets.extend(re.findall(r"`(\{[\[{\"].*?\}|\[(?:\d|\").*?\])`", text))
    for snippet in snippets:
        try:
            parse_json(snippet)
        except ValueError as error:
            raise ValueError(f"{source.relative_to(REPO)}: {error} in {snippet!r}") from error
    text = re.sub(r"`[^`\n]*`", "", text)
    return sum(check_link(source, dest) for dest in LINK.findall(text)), len(snippets)


def check_pack(version, pack, metadata):
    legacy = version == "1.20.1"
    object_input = legacy or version == "1.21.1"
    result_id = "item" if legacy else "id"
    string_color = legacy or version.endswith("-fabric")
    recipe_dir = "recipes" if legacy else "recipe"
    recipe_types = {
        "compress_rabbit_hide": "compressor",
        "shaped_brick": "shaped_table",
        "shapeless_cookie": "shapeless_table",
    }
    pack_meta = {"pack_format": metadata} if isinstance(metadata, int) else {
        "min_format": metadata, "max_format": metadata
    }
    recipes = {f"data/example/{recipe_dir}/{name}.json": kind for name, kind in recipe_types.items()}
    singularity_path = "data/example/singularities/chorus_fruit.json"
    files = {p.relative_to(pack).as_posix(): parse_json(p.read_text(encoding="utf-8"))
             for p in pack.rglob("*") if p.is_file() and p.suffix in (".json", ".mcmeta")}
    require(files.keys() == recipes.keys() | {"pack.mcmeta", singularity_path}, pack, "unexpected files or paths")
    pack_data = files["pack.mcmeta"]["pack"]
    require({k: v for k, v in pack_data.items() if k != "description"} == pack_meta, pack, "incorrect pack format")
    require(isinstance(pack_data["description"], str) and pack_data["description"], pack, "missing description")

    def check_ingredient(value):
        if object_input:
            require(isinstance(value, dict) and value.keys() == {"item"}, pack, "expected an item object")
            value = value["item"]
        require(isinstance(value, str) and value.startswith("minecraft:"), pack, "expected a vanilla item ID")

    for path, kind in recipes.items():
        data = files[path]
        require(data["type"] == f"avaritia:{kind}", pack, f"wrong serializer in {path}")
        result = data["result"]
        require(result.keys() == {result_id, "count"}, pack, f"wrong result keys in {path}")
        require(result[result_id].startswith("minecraft:") and result["count"] > 0, pack, f"invalid result in {path}")
        if kind == "compressor":
            require(data["inputCount"] > 0 and data["timeCost"] > 0, pack, f"invalid cost in {path}")
            ingredients = [data["ingredient"]]
        elif kind == "shaped_table":
            pattern = data["pattern"]
            require(data["tier"] == 1 and pattern and len(pattern) <= 3, pack, f"invalid shaped tier in {path}")
            require(all(len(row) == len(pattern[0]) <= 3 for row in pattern), pack, f"invalid pattern in {path}")
            require(set("".join(pattern)) - {" "} == data["key"].keys(), pack, f"unmatched pattern key in {path}")
            ingredients = data["key"].values()
        else:
            ingredients = data["ingredients"]
            require(data["tier"] == 2 and 0 < len(ingredients) <= 25, pack, f"invalid shapeless grid in {path}")
        for ingredient in ingredients:
            check_ingredient(ingredient)

    singularity = files[singularity_path]
    require(singularity["name"] == "example:chorus_fruit", pack, "incorrect singularity ID")
    require(singularity["count"] > 0 and singularity["timeCost"] > 0, pack, "invalid singularity cost")
    require(singularity["enabled"] is True and singularity["recipeEnabled"] is True, pack, "example must generate a recipe")
    for key in ("overlayColor", "underlayColor"):
        color = singularity[key]
        valid = (isinstance(color, str) and re.fullmatch(r"[0-9a-fA-F]{6}", color)) if string_color else (
            type(color) is int and 0 <= color <= 0xFFFFFF
        )
        require(valid, pack, f"invalid {key} representation")
    check_ingredient(singularity["ingredient"])
    return len(files)


def main():
    documents = sorted(SKILL.rglob("*.md"))
    links, snippets = map(sum, zip(*(check_markdown(path) for path in documents)))
    packs = {path.name: path for path in EXAMPLES.iterdir() if path.is_dir()}
    require(packs.keys() == {f"avaritia-example-{version}" for version in PACKS}, EXAMPLES, "unexpected pack folders")
    files = sum(check_pack(version, packs[f"avaritia-example-{version}"], metadata)
                for version, metadata in PACKS.items())
    print(f"Verified {len(documents)} Markdown files, {links} local links, {snippets} JSON snippets, "
          f"{len(packs)} example packs and {files} pack JSON files.")


if __name__ == "__main__":
    main()
