# Neptune Shader
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Checks every jar in dist against every Minecraft release it says it runs on, without starting the game.

For each release the game jar is read and its names are put into the names the jar uses at runtime (intermediary
for Fabric, Mojang names, or Mojang classes with SRG members for Forge 1.17 to 1.20.4). Then every class, field
and method the jar touches must be there, and every mixin must find its target class, the methods it injects into,
a handler that fits them, the call it waits for, and the fields it shadows or reads.

    python tools/checkmod.py               every jar
    python tools/checkmod.py fabric-1.21   only jars whose target name starts like this
"""
import hashlib
import io
import json
import re
import struct
import sys
import urllib.request
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import buildmod  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
DIST = ROOT / "dist"
HOME = Path.home() / ".gradle" / "caches"
CACHE = HOME / "neptune-check"
LOOM = HOME / "fabric-loom"
HEADERS = {"User-Agent": "neptune-local/1.0"}
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
GAME = ("net/minecraft/", "com/mojang/blaze3d/", "com/mojang/math/")


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS), timeout=300) as r:
        return r.read()


def cached(name, url, sha1=None):
    path = CACHE / name
    if not path.is_file():
        data = get(url)
        if sha1 and hashlib.sha1(data).hexdigest() != sha1:
            sys.exit(f"sha1 tutmadı: {url}")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    return path


# ---------------------------------------------------------------- class files

class Klass:
    __slots__ = ("name", "super", "faces", "fields", "methods", "pool", "data", "code")


def utf(pool, i):
    return pool[i][1]


def parse(data, code=False):
    """Reads a class file: names, members, constant pool refs, annotations and, if asked, the calls of each method."""
    k = Klass()
    k.data = data
    pos = 8
    count = struct.unpack_from(">H", data, pos)[0]
    pos += 2
    pool = [None] * count
    i = 1
    while i < count:
        tag = data[pos]
        if tag == 1:
            n = struct.unpack_from(">H", data, pos + 1)[0]
            pool[i] = (1, data[pos + 3:pos + 3 + n].decode("utf-8", "replace"))
            pos += 3 + n
        elif tag in (7, 8, 16, 19, 20):
            pool[i] = (tag, struct.unpack_from(">H", data, pos + 1)[0])
            pos += 3
        elif tag in (3, 4):
            pool[i] = (tag, None)
            pos += 5
        elif tag in (5, 6):
            pool[i] = (tag, None)
            pos += 9
            i += 1
        elif tag in (9, 10, 11, 12, 17, 18):
            pool[i] = (tag, struct.unpack_from(">HH", data, pos + 1))
            pos += 5
        elif tag == 15:
            pool[i] = (tag, struct.unpack_from(">BH", data, pos + 1))
            pos += 4
        else:
            raise ValueError(f"tag {tag}")
        i += 1
    k.pool = pool
    access, this, sup, nf = struct.unpack_from(">HHHH", data, pos)
    pos += 8
    k.name = utf(pool, pool[this][1])
    k.super = utf(pool, pool[sup][1]) if sup else None
    k.faces = [utf(pool, pool[struct.unpack_from(">H", data, pos + 2 * j)[0]][1]) for j in range(nf)]
    pos += 2 * nf
    k.fields, k.methods, k.code = [], [], {}
    for kind in (k.fields, k.methods):
        n = struct.unpack_from(">H", data, pos)[0]
        pos += 2
        for _ in range(n):
            acc, ni, di, na = struct.unpack_from(">HHHH", data, pos)
            pos += 8
            member = [utf(pool, ni), utf(pool, di), acc, []]
            for _ in range(na):
                an, length = struct.unpack_from(">HI", data, pos)
                body = data[pos + 6:pos + 6 + length]
                aname = utf(pool, an)
                if aname in ("RuntimeInvisibleAnnotations", "RuntimeVisibleAnnotations"):
                    member[3] += annotations(pool, body)
                elif aname == "Code" and code and kind is k.methods:
                    k.code[(member[0], member[1])] = calls(pool, body)
                pos += 6 + length
            kind.append(member)
    k.fields = [tuple(f) for f in k.fields]
    k.methods = [tuple(m) for m in k.methods]
    n = struct.unpack_from(">H", data, pos)[0]
    pos += 2
    k_annotations = []
    for _ in range(n):
        an, length = struct.unpack_from(">HI", data, pos)
        if utf(pool, an) in ("RuntimeInvisibleAnnotations", "RuntimeVisibleAnnotations"):
            k_annotations += annotations(pool, data[pos + 6:pos + 6 + length])
        pos += 6 + length
    k.data = k_annotations
    return k


def annotations(pool, body):
    out, pos = [], 2
    for _ in range(struct.unpack_from(">H", body, 0)[0]):
        value, pos = annotation(pool, body, pos)
        out.append(value)
    return out


def annotation(pool, body, pos):
    kind, n = struct.unpack_from(">HH", body, pos)
    pos += 4
    values = {}
    for _ in range(n):
        name = utf(pool, struct.unpack_from(">H", body, pos)[0])
        values[name], pos = element(pool, body, pos + 2)
    return (utf(pool, kind), values), pos


def element(pool, body, pos):
    tag = chr(body[pos])
    pos += 1
    if tag in "BCDFIJSZs":
        i = struct.unpack_from(">H", body, pos)[0]
        return (pool[i][1] if pool[i][0] == 1 else None), pos + 2
    if tag == "e":
        return utf(pool, struct.unpack_from(">H", body, pos + 2)[0]), pos + 4
    if tag == "c":
        return ("class", utf(pool, struct.unpack_from(">H", body, pos)[0])), pos + 2
    if tag == "@":
        return annotation(pool, body, pos)
    if tag == "[":
        n = struct.unpack_from(">H", body, pos)[0]
        pos += 2
        items = []
        for _ in range(n):
            item, pos = element(pool, body, pos)
            items.append(item)
        return items, pos
    raise ValueError(tag)


# Length of each opcode, 0 marks the ones with their own rules
SIZES = [1] * 256
for op in (16, 18, 21, 22, 23, 24, 25, 54, 55, 56, 57, 58, 169, 188):
    SIZES[op] = 2
for op in (17, 19, 20, 132, 153, 154, 155, 156, 157, 158, 159, 160, 161, 162, 163, 164, 165, 166, 167, 168, 178,
           179, 180, 181, 182, 183, 184, 187, 189, 192, 193, 198, 199):
    SIZES[op] = 3
SIZES[197] = 4
for op in (185, 186, 200, 201):
    SIZES[op] = 5
SIZES[170] = SIZES[171] = SIZES[196] = 0


def calls(pool, body):
    """Every method a Code attribute invokes, as (owner, name, desc)."""
    length = struct.unpack_from(">I", body, 4)[0]
    code = body[8:8 + length]
    out, pc = set(), 0
    while pc < len(code):
        op = code[pc]
        if 182 <= op <= 185:
            ref = pool[struct.unpack_from(">H", code, pc + 1)[0]]
            owner, nat = ref[1]
            name, desc = pool[nat][1]
            out.add((utf(pool, pool[owner][1]), utf(pool, name), utf(pool, desc)))
        if op == 170:
            p = (pc + 4) & ~3
            low, high = struct.unpack_from(">ii", code, p + 4)
            pc = p + 12 + 4 * (high - low + 1)
        elif op == 171:
            p = (pc + 4) & ~3
            pairs = struct.unpack_from(">i", code, p + 4)[0]
            pc = p + 8 + 8 * pairs
        elif op == 196:
            pc += 6 if code[pc + 1] == 132 else 4
        else:
            pc += SIZES[op]
    return out


# ---------------------------------------------------------------- mappings

def descmap(desc, classes):
    return re.sub(r"L([^;]+);", lambda m: "L" + classes.get(m[1], m[1]) + ";", desc)


def proguard(text):
    """Mojang's mappings, as obf -> named for classes, and (obf owner, obf name, obf desc) -> named for members."""
    named = {}
    current = None
    members = []
    for line in text.splitlines():
        if not line or line.startswith("#"):
            continue
        if not line.startswith(" "):
            left, obf = line.rstrip(":").split(" -> ")
            current = (left.replace(".", "/"), obf.replace(".", "/"))
            named[current[1]] = current[0]
        else:
            members.append((current[1], line.strip()))
    back = {v: k for k, v in named.items()}
    prims = {"void": "V", "boolean": "Z", "byte": "B", "char": "C", "short": "S", "int": "I", "long": "J",
             "float": "F", "double": "D"}

    def jtype(t):
        dims = t.count("[]")
        t = t.replace("[]", "")
        base = prims.get(t) or "L" + back.get(t.replace(".", "/"), t.replace(".", "/")) + ";"
        return "[" * dims + base

    methods, fields = {}, {}
    for owner, line in members:
        left, obf = line.split(" -> ")
        left = re.sub(r"^\d+:\d+:", "", left)
        kind, name = left.split(" ", 1)
        if "(" in name:
            name, args = name[:-1].split("(", 1)
            desc = "(" + "".join(jtype(a) for a in args.split(",") if a) + ")" + jtype(kind)
            methods[(owner, obf, desc)] = name
        else:
            fields[(owner, obf)] = name
    return named, methods, fields


def tiny(text):
    classes, methods, fields = {}, {}, {}
    owner = None
    for line in text.splitlines()[1:]:
        parts = line.split("\t")
        if parts[0] == "c":
            owner = parts[1]
            classes[parts[1]] = parts[2]
        elif len(parts) >= 5 and parts[0] == "" and parts[1] == "m":
            methods[(owner, parts[3], parts[2])] = parts[4]
        elif len(parts) >= 5 and parts[0] == "" and parts[1] == "f":
            fields[(owner, parts[3])] = parts[4]
    return classes, methods, fields


def tsrg2(text):
    methods, fields = {}, {}
    owner = None
    for line in text.splitlines()[1:]:
        if line.startswith("\t\t"):
            continue
        parts = line.split()
        if not line.startswith("\t"):
            owner = parts[0]
        elif len(parts) == 4:
            methods[(owner, parts[0], parts[1])] = parts[2]
        elif len(parts) == 3:
            fields[(owner, parts[0])] = parts[1]
    return methods, fields


# ---------------------------------------------------------------- one release

class Game:
    """One release in one runtime namespace: classes by name, each with super, interfaces, fields and methods."""

    def __init__(self, version, space, info):
        self.version, self.space = version, space
        jar = LOOM / version / "minecraft-client.jar"
        if not jar.is_file():
            d = info["downloads"]["client"]
            jar = cached(f"{version}/client.jar", d["url"], d["sha1"])
        self.zip = zipfile.ZipFile(jar)
        self.cls, self.mth, self.fld = {}, {}, {}
        if space == "intermediary":
            raw = zipfile.ZipFile(io.BytesIO(cached(f"{version}/intermediary.jar",
                f"https://maven.fabricmc.net/net/fabricmc/intermediary/{version}/intermediary-{version}-v2.jar").read_bytes()))
            self.cls, self.mth, self.fld = tiny(raw.read("mappings/mappings.tiny").decode())
        elif space in ("named", "srg") and "client_mappings" in info["downloads"]:
            d = info["downloads"]["client_mappings"]
            text = cached(f"{version}/client.txt", d["url"], d["sha1"]).read_text(encoding="utf-8")
            self.cls, self.mth, self.fld = proguard(text)
            if space == "srg":
                raw = zipfile.ZipFile(cached(f"{version}/mcp.zip",
                    f"https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/{version}/mcp_config-{version}.zip"))
                self.mth, self.fld = tsrg2(raw.read("config/joined.tsrg").decode())
        self.obf = {}
        for entry in self.zip.namelist():
            if entry.endswith(".class"):
                self.obf[self.cls.get(entry[:-6], entry[:-6])] = entry
        self.parsed = {}
        self.parents = {}

    def up(self, obf):
        """Super class and interfaces of an obfuscated class, read straight from the jar."""
        if obf not in self.parents:
            try:
                data = self.zip.read(obf + ".class")
            except KeyError:
                self.parents[obf] = []
                return []
            k = parse(data)
            self.parents[obf] = ([k.super] if k.super else []) + k.faces
        return self.parents[obf]

    def member(self, table, owner, name, desc):
        """Mapped name of a member, also when only a super type lists it (an override)."""
        seen, todo = set(), [owner]
        while todo:
            c = todo.pop(0)
            if c in seen:
                continue
            seen.add(c)
            key = (c, name, desc) if desc is not None else (c, name)
            if key in table:
                return table[key]
            todo += self.up(c)
        return name

    def get(self, name):
        if name not in self.parsed:
            entry = self.obf.get(name)
            if entry is None:
                self.parsed[name] = None
            else:
                k = parse(self.zip.read(entry), code=True)
                o = k.name
                k.name = name
                k.super = self.cls.get(k.super, k.super) if k.super else None
                k.faces = [self.cls.get(f, f) for f in k.faces]
                k.fields = [(self.fld.get((o, f[0]), f[0]), descmap(f[1], self.cls), f[2]) for f in k.fields]
                k.methods = [(self.member(self.mth, o, m[0], m[1]) if not m[0].startswith("<") else m[0],
                              descmap(m[1], self.cls), m[2]) for m in k.methods]
                k.code = {(self.member(self.mth, o, n, d), descmap(d, self.cls)):
                          {(self.cls.get(a, a), self.member(self.mth, a, b, c), descmap(c, self.cls)) for a, b, c in v}
                          for (n, d), v in k.code.items()}
                self.parsed[name] = k
        return self.parsed[name]

    def find(self, owner, name, desc, field):
        """True if the member is there, None if the search left the game (a JDK class), False if it is missing."""
        seen, todo, outside = set(), [owner], False
        while todo:
            c = todo.pop()
            if c in seen:
                continue
            seen.add(c)
            k = self.get(c)
            if k is None:
                if not c.startswith(GAME):
                    outside = True
                continue
            for m in (k.fields if field else k.methods):
                if m[0] == name and (desc is None or m[1] == desc):
                    return True
            if k.super:
                todo.append(k.super)
            todo += k.faces
        return None if outside else False


# ---------------------------------------------------------------- one jar against one release

def space(target):
    loader, mc = target[1], buildmod.number(target[2])
    if mc >= (26,):
        return "named"
    if loader == "fabric":
        return "intermediary"
    if loader == "forge" and mc < (1, 20, 6):
        return "srg"
    return "named"


def ours(name):
    return name.startswith("woldan/")


def game(name):
    return name.startswith(GAME) or name.startswith("L") and name[1:].startswith(GAME)


def args(desc):
    return re.findall(r"\[*(?:[ZBCSIJFDV]|L[^;]+;)", desc[1:desc.index(")")])


def check(jar, target, g):
    errors = []
    z = zipfile.ZipFile(jar)
    refmap = {}
    if "neptuneaudio.refmap.json" in z.namelist():
        refmap = json.loads(z.read("neptuneaudio.refmap.json")).get("mappings", {})
    config = json.loads(z.read("neptuneaudio.mixins.json"))
    for entry in sorted(n for n in z.namelist() if n.endswith(".class")):
        k = parse(z.read(entry))
        where = k.name.rsplit("/", 1)[-1]
        mixin = next((a for a in k.data if a[0] == "Lorg/spongepowered/asm/mixin/Mixin;"), None)
        pseudo = any(a[0] == "Lorg/spongepowered/asm/mixin/Pseudo;" for a in k.data)
        if mixin is None:
            # Plain class: every game class and member it touches has to be there
            for i, c in enumerate(k.pool):
                if c is None:
                    continue
                if c[0] == 7:
                    name = utf(k.pool, c[1]).lstrip("[")
                    name = name[1:-1] if name.startswith("L") else name
                    if name.startswith(GAME) and g.get(name) is None:
                        errors.append(f"{where}: {name} yok")
                elif c[0] in (9, 10, 11):
                    owner = utf(k.pool, k.pool[c[1][0]][1])
                    name, desc = (utf(k.pool, x) for x in k.pool[c[1][1]][1])
                    if owner.startswith(GAME) and g.find(owner, name, desc, c[0] == 9) is False:
                        errors.append(f"{where}: {owner.rsplit('/', 1)[-1]}.{name}{desc if c[0] != 9 else ''} yok")
            continue
        # Mixin
        if k.name.rsplit("/", 1)[-1] not in config.get("client", []):
            continue
        values = mixin[1]
        targets = [v[1][1:-1] if v[1].startswith("L") else v[1] for v in values.get("value", [])] + [t.replace(".", "/") for t in values.get("targets", [])]
        remap = values.get("remap") != "false" and values.get("remap") is not False
        refs = refmap.get(k.name, {})
        for t in targets:
            tk = g.get(t)
            if tk is None:
                if not pseudo and remap:
                    errors.append(f"{where}: hedef {t} yok")
                continue
            for f in k.fields:
                for a in f[3]:
                    if a[0] == "Lorg/spongepowered/asm/mixin/Shadow;":
                        if g.find(t, f[0], f[1], True) is False:
                            errors.append(f"{where}: shadow alan {f[0]} yok")
            for m in k.methods:
                for a in m[3]:
                    kind, val = a
                    if kind == "Lorg/spongepowered/asm/mixin/Shadow;":
                        if g.find(t, m[0], m[1], False) is False:
                            errors.append(f"{where}: shadow metot {m[0]} yok")
                    elif kind == "Lorg/spongepowered/asm/mixin/gen/Accessor;":
                        name = refs.get(val.get("value", ""), val.get("value", ""))
                        name = name.split(":")[0]
                        want = m[1][m[1].index(")") + 1:] if m[1].startswith("()") else args(m[1])[0]
                        if not any(f[0] == name and f[1] == want for f in tk.fields):
                            errors.append(f"{where}: accessor alanı {name} {want} yok")
                    elif kind in ("Lorg/spongepowered/asm/mixin/injection/Inject;",
                                  "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;"):
                        if val.get("remap") is False or val.get("remap") == "false" or not remap:
                            continue
                        need = val.get("require") != 0 and val.get("require") != "0"
                        for spec in val.get("method", []):
                            spec = refs.get(spec, spec)
                            if spec.startswith("L"):
                                spec = spec[spec.index(";") + 1:]
                            name, desc = (spec.split("(", 1)[0], "(" + spec.split("(", 1)[1]) if "(" in spec else (spec, None)
                            hits = [x for x in tk.methods if x[0] == name and (desc is None or x[1] == desc)]
                            if not hits:
                                if need:
                                    errors.append(f"{where}: {t.rsplit('/', 1)[-1]}.{spec} yok")
                                continue
                            if kind.endswith("Inject;"):
                                mine = args(m[1])
                                info = mine[-1] if mine else ""
                                for h in hits:
                                    theirs = args(h[1])
                                    ret = h[1][h[1].index(")") + 1:]
                                    wanted = "Returnable" in info
                                    if (ret != "V") != wanted or theirs[:len(mine) - 1] != mine[:-1]:
                                        errors.append(f"{where}: {m[0]} imzası {name}{h[1]} ile uyuşmuyor")
                            for at in val.get("at", []):
                                atv = at[1]
                                if atv.get("value") == "INVOKE":
                                    tgt = refs.get(atv.get("target"), atv.get("target"))
                                    mo = re.match(r"L([^;]+);([^(]+)(\(.*)", tgt)
                                    if not mo:
                                        continue
                                    owner, cname, cdesc = mo.groups()
                                    if not any((owner, cname, cdesc) in tk.code.get((h[0], h[1]), set()) for h in hits):
                                        errors.append(f"{where}: {name} içinde {owner.rsplit('/', 1)[-1]}.{cname} çağrısı yok")
    return sorted(set(errors))


# ---------------------------------------------------------------- all of it

def main():
    args_ = [a for a in sys.argv[1:] if not a.startswith("--")]
    manifest = json.loads(get(MANIFEST))
    releases = [v for v in manifest["versions"] if v["type"] == "release"]
    releases.reverse()
    order = [v["id"] for v in releases]
    urls = {v["id"]: v["url"] for v in releases}
    jars = {}
    for t in buildmod.TARGETS:
        if args_ and not any(t[0].startswith(a) for a in args_):
            continue
        jar = DIST / f"NeptuneAudio-{buildmod.version(t)}.jar"
        if not jar.is_file():
            print(f"{t[0]}: jar yok")
            continue
        low, high = buildmod.number(t[3]), buildmod.number(t[4])
        versions = [v for v in order if low <= buildmod.number(v) <= high]
        jars[t[0]] = (t, jar, versions)
    bad = 0
    for version in order:
        users = [(n, t, j) for n, (t, j, vs) in jars.items() if version in vs]
        if not users:
            continue
        info = json.loads(get(urls[version]))
        games = {}
        for name, target, jar in users:
            sp = space(target)
            if sp not in games:
                games[sp] = Game(version, sp, info)
            errors = check(jar, target, games[sp])
            if errors:
                bad += 1
                print(f"{name} @ {version}: {len(errors)} sorun")
                for e in errors[:25]:
                    print("   ", e)
            else:
                print(f"{name} @ {version}: temiz")
    print("Bitti" if not bad else f"{bad} jar/sürüm çiftinde sorun var")


if __name__ == "__main__":
    main()
