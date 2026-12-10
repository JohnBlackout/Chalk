"""
Builds src/main/resources for the 1.20.1 Forge backport from the Chalk 2.0.4 (1.21.1 multiplatform) sources.

Usage: python tools/convert_resources.py <path to Chalk 1.21.1-multiplatform checkout> <output resources dir>

- assets: copied as-is (common/src/main + common/src/generated), mark block model gets a particle texture.
- data: 1.21 -> 1.20.1 formats (plural folder names, recipe "id" -> "item", c: -> forge: tags,
  set_components dyed_color -> set_nbt display.color, neoforge: loot conditions -> forge:, advancement
  location "structures" -> "structure"/"structure_tag", item predicates, icons with nbt).
"""
import json
import shutil
import sys
from pathlib import Path

src = Path(sys.argv[1])
out = Path(sys.argv[2])

COMMON_MAIN = src / "common/src/main/resources"
COMMON_GEN = src / "common/src/generated/resources"


def write(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def load(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def rgb(value: int) -> int:
    return value & 0xFFFFFF


# ---------------------------------------------------------------- assets
for root in (COMMON_MAIN, COMMON_GEN):
    assets = root / "assets"
    if assets.exists():
        shutil.copytree(assets, out / "assets", dirs_exist_ok=True)

write(out / "assets/chalk/models/block/mark.json", {"textures": {"particle": "chalk:block/mark/dot"}})

shutil.copy2(COMMON_MAIN / "icon.png", out / "icon.png")
write(out / "pack.mcmeta", {"pack": {"description": "Chalk resources", "pack_format": 15}})

data = out / "data"

# ---------------------------------------------------------------- mark symbols (same format)
shutil.copytree(COMMON_GEN / "data/chalk/chalk/mark_symbol", data / "chalk/chalk/mark_symbol", dirs_exist_ok=True)

# ---------------------------------------------------------------- tags
for kind_old, kind_new in (("block", "blocks"), ("item", "items")):
    for f in (COMMON_GEN / f"data/chalk/tags/{kind_old}").glob("*.json"):
        write(data / f"chalk/tags/{kind_new}/{f.name}", load(f))


# ---------------------------------------------------------------- recipes
def convert_ingredient(ing):
    if "tag" in ing:
        tag = ing["tag"]
        if tag == "c:slime_balls":
            tag = "forge:slimeballs"
        return {"tag": tag}
    return ing


for f in (COMMON_GEN / "data/chalk/recipe").glob("*.json"):
    r = load(f)
    if "key" in r:
        r["key"] = {k: convert_ingredient(v) for k, v in r["key"].items()}
    if "ingredients" in r:
        r["ingredients"] = [convert_ingredient(i) for i in r["ingredients"]]
    res = r["result"]
    r["result"] = {"item": res["id"], "count": res.get("count", 1)}
    write(data / f"chalk/recipes/{f.name}", r)

# Create cardboard recipe (only when Create is installed)
cardboard = load(src / "neoforge/src/main/resources/data/chalk/recipe/chalk_box_from_cardboard.json")
cardboard.pop("neoforge:conditions", None)
cardboard["conditions"] = [{"type": "forge:mod_loaded", "modid": "create"}]
cardboard["key"] = {k: convert_ingredient(v) for k, v in cardboard["key"].items()}
cardboard["result"] = {"item": cardboard["result"]["id"], "count": cardboard["result"].get("count", 1)}
write(data / "chalk/recipes/chalk_box_from_cardboard.json", cardboard)

# Dyeing (replaces 1.21's minecraft:dyeable tag + armor dye recipe)
write(data / "chalk/recipes/chalk_dyeing.json", {"type": "chalk:chalk_dyeing", "category": "misc"})


# ---------------------------------------------------------------- loot tables
def item_snbt_tag(comps):
    """1.21 item components -> 1.20.1 item 'tag' SNBT parts."""
    parts = []
    for key in comps:
        if key not in ("minecraft:damage", "minecraft:dyed_color"):
            raise ValueError(f"Unknown item component {key}")
    if "minecraft:damage" in comps:
        parts.append("Damage:%d" % comps["minecraft:damage"])
    if "minecraft:dyed_color" in comps:
        parts.append("display:{color:%d}" % rgb(comps["minecraft:dyed_color"]["rgb"]))
    return parts


def convert_loot_function(fn):
    if fn.get("function") == "minecraft:set_components":
        comps = fn.get("components", {})
        parts = []
        for key, value in comps.items():
            if key == "minecraft:dyed_color":
                parts.append("display:{color:%d}" % rgb(value["rgb"]))
            elif key == "chalk:chalk_box_contents":
                items = []
                for slot, item in enumerate(value.get("items", [])):
                    if not item:
                        continue
                    tag = item_snbt_tag(item.get("components", {}))
                    entry = 'Slot:%db,id:"%s",Count:%db' % (slot, item["id"], item.get("count", 1))
                    if tag:
                        entry += ",tag:{%s}" % ",".join(tag)
                    items.append("{%s}" % entry)
                box = "Items:[%s],Selected:%d" % (",".join(items), value.get("selected", -1))
                if value.get("glow", 0):
                    box += ",Glow:%d" % value["glow"]
                parts.append("ChalkBoxContents:{%s}" % box)
            else:
                raise ValueError(f"Unknown components in {fn}")
        return {"function": "minecraft:set_nbt", "tag": "{%s}" % ",".join(parts)}
    return fn


for f in (COMMON_GEN / "data/chalk/loot_table/chests").glob("*.json"):
    t = load(f)
    for pool in t.get("pools", []):
        for entry in pool.get("entries", []):
            if "functions" in entry:
                entry["functions"] = [convert_loot_function(fn) for fn in entry["functions"]]
    write(data / f"chalk/loot_tables/chests/{f.name}", t)


# ---------------------------------------------------------------- global loot modifiers
def convert_condition(c):
    if c.get("condition") == "neoforge:loot_table_id":
        return {"condition": "forge:loot_table_id", "loot_table_id": c["loot_table_id"]}
    if c.get("condition") == "minecraft:any_of":
        # 1.20.1 name: minecraft:alternative
        return {"condition": "minecraft:alternative", "terms": [convert_condition(t) for t in c["terms"]]}
    return c


for f in (COMMON_MAIN / "data/chalk/loot_modifiers").glob("*.json"):
    m = load(f)
    m["conditions"] = [convert_condition(c) for c in m["conditions"]]
    write(data / f"chalk/loot_modifiers/{f.name}", m)

glm = load(src / "neoforge/src/main/resources/data/neoforge/loot_modifiers/global_loot_modifiers.json")
write(data / "forge/loot_modifiers/global_loot_modifiers.json", glm)


# ---------------------------------------------------------------- advancements
def convert_icon(icon):
    new = {"item": icon["id"]}
    comps = icon.get("components", {})
    if "minecraft:dyed_color" in comps:
        new["nbt"] = "{display:{color:%d}}" % rgb(comps["minecraft:dyed_color"]["rgb"])
    return new


def convert_item_predicate(p):
    items = p.get("items")
    if isinstance(items, str):
        if items.startswith("#"):
            tag = items[1:]
            if tag == "c:slime_balls":
                tag = "forge:slimeballs"
            return {"tag": tag}
        return {"items": [items]}
    return p


def convert_location(loc):
    """1.21 'structures' (id or #tag) -> 1.20.1 'structure' (single id). Tags handled by the caller."""
    loc = dict(loc)
    structure_tag = None
    if "structures" in loc:
        s = loc.pop("structures")
        if isinstance(s, str) and s.startswith("#"):
            structure_tag = s
        else:
            loc["structure"] = s if isinstance(s, str) else s[0]
    return loc, structure_tag


def convert_criterion(name, crit):
    trigger = crit["trigger"]
    cond = dict(crit.get("conditions", {}))
    if trigger == "minecraft:inventory_changed":
        cond["items"] = [convert_item_predicate(p) for p in cond.get("items", [])]
    if trigger in ("chalk:mark_drawn", "chalk:mark_glowing", "chalk:consecutive_sleeping") and "location" in cond:
        loc, tag = convert_location(cond["location"])
        if loc:
            cond["location"] = loc
        else:
            cond.pop("location")
        if tag:
            cond["structure_tag"] = tag
    if trigger == "chalk:mark_drawn" and "surface" in cond:
        blocks = cond["surface"].get("blocks")
        if isinstance(blocks, str) and blocks.startswith("#"):
            cond["surface"] = {"tag": blocks[1:]}
        elif isinstance(blocks, str):
            cond["surface"] = {"blocks": [blocks]}
    return {"trigger": trigger, "conditions": cond} if cond else {"trigger": trigger}


# Structures missing in 1.20.1
MISSING_STRUCTURES = {"minecraft:trial_chambers"}

for f in (COMMON_GEN / "data/chalk/advancement").rglob("*.json"):
    a = load(f)
    if "display" in a:
        a["display"]["icon"] = convert_icon(a["display"]["icon"])
    criteria = {}
    for name, crit in a["criteria"].items():
        loc = crit.get("conditions", {}).get("location", {})
        if loc.get("structures") in MISSING_STRUCTURES:
            continue
        criteria[name] = convert_criterion(name, crit)
    a["criteria"] = criteria
    a["requirements"] = [[c for c in group if c in criteria] for group in a["requirements"]]
    a["requirements"] = [g for g in a["requirements"] if g]
    a.pop("sends_telemetry_event", None)
    write(data / "chalk/advancements" / f.relative_to(COMMON_GEN / "data/chalk/advancement"), a)

print("done")
