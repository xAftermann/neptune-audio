# Neptune Shader
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Builds NeptuneAudio for every Minecraft version and loader from the one source in src and puts the jars into dist.

The source holds the code of every version side by side. A line like `//? if >=1.20.5` starts a block that only
counts for those versions, `//? elif`, `//? else` and `//? end` go on from there. Lines that do not count stay in the
file behind `//~ `, so the source is always ready for the main target (MAIN). `//? only forge` near the top of a
file keeps the whole file to those targets. A condition is a version comparison (>=1.20.5, <1.19, ==1.21.1), a loader
(fabric, forge, neoforge, each also with ! in front), joined with && and ||.

    python tools/buildmod.py              every target
    python tools/buildmod.py fabric-1.21  only the targets whose name starts like this
    python tools/buildmod.py --check      only checks that the source is written for MAIN
    python tools/buildmod.py --groups     prints the targets in small groups as JSON, for GitHub Actions
"""
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DIST = ROOT / "dist"
WORK = ROOT / "build" / "targets"
SOURCE = ROOT / "src" / "main"
LOADER = "0.20.1"
LOOM = "1.20.2"
FORGEGRADLE = "7.0.42"
MODDEV = "2.0.151"
FG6 = "6.0.54"
MIXINGRADLE = "0.7.38"
# ForgeGradle 6 still runs only on Gradle 8 and a JDK Gradle 8 knows
GRADLE8 = "8.14.3"


def properties(path):
    """The key=value lines of a properties file."""
    lines = (line.strip() for line in path.read_text(encoding="utf-8").splitlines())
    return dict(line.split("=", 1) for line in lines if line and not line.startswith("#"))


CENTRAL = properties(ROOT / "version.properties")
VERSION = CENTRAL["version"]
# name, loader, version built against, oldest and newest version the jar is for
TARGETS = [(key[7:], key[7:].split("-")[0], *value.split(",")) for key, value in CENTRAL.items() if key.startswith("target.")]
# The resource pack format of each version built against, from the version.json of the game
PACKFORMAT = {"1.14.4": 4, "1.15.2": 5, "1.16.5": 6, "1.17.1": 7, "1.18.1": 8, "1.18.2": 8, "1.19.2": 9,
              "1.19.3": 12, "1.19.4": 13, "1.20.1": 15, "1.20.2": 18, "1.20.4": 22, "1.20.6": 32, "1.21.1": 34,
              "1.21.3": 42, "1.21.4": 46, "1.21.5": 55, "1.21.8": 64, "1.21.10": 69, "1.21.11": 75,
              "26.1.2": 84, "26.2": 88, "26.3": 97, "26.4.1": 104}
# The Forge and NeoForge build each version is compiled against, the newest one there is
FORGE = {"1.16.5": "36.2.42", "1.17.1": "37.1.1", "1.18.1": "39.1.2", "1.18.2": "40.3.12", "1.19.2": "43.5.2",
         "1.19.3": "44.1.23", "1.19.4": "45.4.5", "1.20.1": "47.4.32", "1.20.2": "48.1.0", "1.20.4": "49.2.13",
         "1.20.6": "50.2.17", "1.21.1": "52.1.22", "1.21.3": "53.1.16", "1.21.4": "54.1.22", "1.21.5": "55.1.18",
         "1.21.8": "58.1.26", "1.21.10": "60.1.18", "1.21.11": "61.2.6", "26.1.2": "64.1.8", "26.2": "65.1.10",
         "26.3": "66.1.13", "26.4.1": "68.0.1"}
# MDG has no bundle for NeoForge 20.2, that one is built on plain 1.20.2 with the loader it shipped with
NEOFORM = {"1.20.2": ("1.20.2-20241215.201144", "1.0.16")}
NEOFORGE = {"1.20.4": "20.4.253", "1.20.6": "20.6.144", "1.21.1": "21.1.268",
            "1.21.3": "21.3.100", "1.21.4": "21.4.161", "1.21.5": "21.5.101", "1.21.8": "21.8.57",
            "1.21.10": "21.10.64", "1.21.11": "21.11.48", "26.1.2": "26.1.2.130", "26.2": "26.2.0.95",
            "26.3": "26.3.0.119", "26.4.1": "26.4.1.4-beta"}
MAIN = "fabric-1.21"
HEADER = "// Neptune Shader\n// woldan wno91x xafterman xaeonn\n// Copyright 2026. All rights reserved.\n\n"
DESCRIPTION = ("Water, sea, fire, portal and damage sounds, underwater acoustics and footprints for Neptune Shader. "
               "Client only, sends nothing to game servers.")
AUTHORS = ["woldan", "wno91x", "xafterman", "xaeonn"]


def number(text):
    parts = [int(p) for p in text.split(".")]
    return tuple(parts + [0] * (3 - len(parts)))


def java(mc):
    v = number(mc)
    return 8 if v < (1, 17) else 16 if v < (1, 18) else 17 if v < (1, 20, 5) else 21 if v < (26,) else 25




def holds(condition, target):
    name, loader, mc = target[0], target[1], number(target[2])
    def atom(a):
        a = a.strip()
        if a.startswith("!"):
            return not atom(a[1:])
        if a in ("fabric", "forge", "neoforge"):
            return loader == a
        found = re.fullmatch(r"(>=|<=|==|!=|>|<)\s*([\d.]+)", a)
        if not found:
            raise ValueError(f"Anlaşılmayan koşul: {a}")
        other = number(found[2])
        return {">=": mc >= other, "<=": mc <= other, "==": mc == other, "!=": mc != other, ">": mc > other, "<": mc < other}[found[1]]
    return any(all(atom(a) for a in part.split("&&")) for part in condition.split("||"))


DIRECTIVE = re.compile(r"^\s*//\? (if|elif|else|end|only)\b ?(.*)$")
HIDDEN = re.compile(r"^(\s*)//~ ?(.*)$")


def process(text, target, where):
    """Returns the text with the lines of other targets hidden, or None when the file is not for this target."""
    out = []
    stack = []  # per open block: [is this branch on, was any branch on, is the block outside on]
    for number_, line in enumerate(text.split("\n"), 1):
        found = DIRECTIVE.match(line)
        if found:
            kind, condition = found[1], found[2].strip()
            if kind == "only":
                if not holds(condition, target):
                    return None
            elif kind == "if":
                outside = all(s[0] for s in stack)
                on = holds(condition, target)
                stack.append([on, on, outside])
            elif kind in ("elif", "else"):
                if not stack:
                    raise ValueError(f"{where}:{number_}: {kind} without if")
                on = not stack[-1][1] and (kind == "else" or holds(condition, target))
                stack[-1][0] = on
                stack[-1][1] |= on
            else:
                if not stack:
                    raise ValueError(f"{where}:{number_}: end without if")
                stack.pop()
            out.append(line)
            continue
        on = all(s[0] for s in stack)
        hidden = HIDDEN.match(line)
        if on and hidden:
            line = hidden[1] + hidden[2]
        elif not on and not hidden and line.strip():
            indent = len(line) - len(line.lstrip())
            line = line[:indent] + "//~ " + line[indent:]
        out.append(line)
    if stack:
        raise ValueError(f"{where}: if without end")
    return "\n".join(out)


def sources(target):
    """Every source file of the target with its text, relative path first."""
    for path in sorted((SOURCE / "java").rglob("*.java")):
        text = process(path.read_text(encoding="utf-8"), target, path.relative_to(ROOT))
        if text is not None:
            yield path.relative_to(SOURCE), text


def find(name):
    return next(t for t in TARGETS if t[0] == name)


def check():
    target = find(MAIN)
    wrong = [str(rel) for rel, text in sources(target) if text != (SOURCE / rel).read_text(encoding="utf-8")]
    for target in TARGETS:
        list(sources(target))
    if wrong:
        sys.exit("Kaynak ana hedefe göre yazılmamış: " + ", ".join(wrong))
    print(f"Kaynak düzgün, {len(TARGETS)} hedef")


def family(target):
    """Targets of one family share one Gradle build, the build plugins of different families do not mix."""
    loader, mc = target[1], number(target[2])
    if loader == "forge":
        if mc >= (1, 20, 6):
            return "forge"
        return "fg6" if mc < (1, 17) or mc >= (1, 20, 2) else "legacyforge"
    return loader


def version(target):
    name, loader, mc, low, high = target
    return f"{VERSION}+{loader}-{low}" + ("" if low == high else f"-{high}")


def mixins(target, files):
    names = sorted(rel.stem for rel, text in files if "/mixin/" in rel.as_posix() and "@Mixin" in text)
    config = {"required": True, "minVersion": "0.8", "package": "woldan.neptuneaudio.mixin",
              "compatibilityLevel": "JAVA_8", "client": names, "injectors": {"defaultRequire": 1}}
    if family(target) in ("legacyforge", "fg6"):
        config["refmap"] = "neptuneaudio.refmap.json"
    return json.dumps(config, indent=2) + "\n"


def fabric(target):
    name, loader, mc, low, high = target
    return json.dumps({
        "schemaVersion": 1, "id": "neptuneaudio", "version": version(target), "name": "NeptuneAudio",
        "description": DESCRIPTION, "authors": AUTHORS, "license": "All-Rights-Reserved", "environment": "client",
        "entrypoints": {"client": ["woldan.neptuneaudio.NeptuneAudio"]}, "mixins": ["neptuneaudio.mixins.json"],
        "depends": {"fabricloader": ">=0.14.0", "minecraft": f">={low} <={high}" if low != high else high,
                    "java": f">={java(mc)}"},
        "suggests": {"sound_physics_remastered": "*"}}, indent=2) + "\n"


def modstoml(target):
    """mods.toml of Forge or neoforge.mods.toml of NeoForge."""
    name, loader, mc, low, high = target
    need = 'type = "required"' if loader == "neoforge" else "mandatory = true"
    lines = ["# Neptune Shader", "# woldan wno91x xafterman xaeonn", "# Copyright 2026. All rights reserved.",
             'modLoader = "javafml"', 'loaderVersion = "[1,)"', 'license = "All-Rights-Reserved"', ""]
    if loader == "neoforge":
        lines += ["[[mixins]]", 'config = "neptuneaudio.mixins.json"', ""]
    lines += ["[[mods]]", 'modId = "neptuneaudio"', f'version = "{version(target)}"', 'displayName = "NeptuneAudio"',
              f'authors = "{", ".join(AUTHORS)}"', f'description = "{DESCRIPTION}"', "",
              "[[dependencies.neptuneaudio]]", 'modId = "minecraft"', need, f'versionRange = "[{low},{high}]"',
              'ordering = "NONE"', 'side = "CLIENT"', ""]
    return "\n".join(lines)


def gradle(target, folder):
    name, loader, mc, low, high = target
    kind = family(target)
    head = f"""version = "{version(target)}"
group = 'woldan.neptuneaudio'
base {{
    archivesName = 'NeptuneAudio'
}}
"""
    tail = f"""
tasks.withType(JavaCompile).configureEach {{
    it.options.encoding = 'UTF-8'
    it.options.release = {java(mc)}
    it.options.compilerArgs << '-Xlint:-options'
}}
"""
    manifest = """
jar {
    manifest {
        attributes 'MixinConfigs': 'neptuneaudio.mixins.json'
    }
}
"""
    if kind == "fg6":
        # ForgeGradle 6 compiles Minecraft itself with JavaCompile tasks too, so only ours is touched, and JDK 8
        # has no --release
        option = f"it.options.release = {java(mc)}" if java(mc) > 8 else "it.sourceCompatibility = '8'\n    it.targetCompatibility = '8'"
        tail = f"""
tasks.named('compileJava') {{
    it.options.encoding = 'UTF-8'
    {option}
}}
"""
    if kind == "forge":
        body = f"""plugins {{
    id 'java'
    id 'net.minecraftforge.gradle'
}}

{head}
repositories {{
    minecraft.mavenizer(it)
    maven fg.forgeMaven
    maven fg.minecraftLibsMaven
    mavenCentral()
}}

dependencies {{
    implementation minecraft.dependency('net.minecraftforge:forge:{mc}-{FORGE[mc]}')
}}
{manifest}"""
    elif kind == "fg6":
        body = f"""plugins {{
    id 'net.minecraftforge.gradle'
    id 'org.spongepowered.mixin'
}}

{head}
minecraft {{
    mappings channel: 'official', version: '{mc}'
}}

repositories {{
    mavenCentral()
}}

dependencies {{
    minecraft 'net.minecraftforge:forge:{mc}-{FORGE[mc]}'
    annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'
}}

mixin {{
    add sourceSets.main, 'neptuneaudio.refmap.json'
    config 'neptuneaudio.mixins.json'
}}

jar.finalizedBy('reobfJar')
{manifest}"""
    elif kind == "legacyforge":
        body = f"""plugins {{
    id 'net.neoforged.moddev.legacyforge'
}}

{head}
legacyForge {{
    version = '{mc}-{FORGE[mc]}'
}}

mixin {{
    add sourceSets.main, 'neptuneaudio.refmap.json'
    config 'neptuneaudio.mixins.json'
}}

dependencies {{
    annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'
}}
{manifest}"""
    elif kind == "neoforge":
        if mc in NEOFORM:
            form, fml = NEOFORM[mc]
            body = f"""plugins {{
    id 'net.neoforged.moddev'
}}

{head}
neoForge {{
    neoFormVersion = '{form}'
}}

repositories {{
    maven {{ url = uri('https://maven.neoforged.net/releases') }}
}}

dependencies {{
    compileOnly 'net.neoforged.fancymodloader:core:{fml}'
    compileOnly 'net.neoforged.fancymodloader:loader:{fml}'
    compileOnly 'net.neoforged.fancymodloader:language-java:{fml}'
    compileOnly 'org.spongepowered:mixin:0.8.5'
}}
"""
        else:
            body = f"""plugins {{
    id 'net.neoforged.moddev'
}}

{head}
neoForge {{
    version = '{NEOFORGE[mc]}'
}}
"""
    else:
        remap = number(mc) < (26,)
        plugin = "net.fabricmc.fabric-loom-remap" if remap else "net.fabricmc.fabric-loom"
        deps = ['    minecraft "com.mojang:minecraft:%s"' % mc]
        if remap:
            deps.append("    mappings loom.officialMojangMappings()")
            deps.append(f'    modImplementation "net.fabricmc:fabric-loader:{LOADER}"')
        else:
            deps.append(f'    implementation "net.fabricmc:fabric-loader:{LOADER}"')
        body = f"""plugins {{
    id '{plugin}'
}}

{head}
dependencies {{
{chr(10).join(deps)}
}}
"""
    (folder / "build.gradle").write_text(HEADER + body + tail, encoding="utf-8")


def prepare(target):
    folder = WORK / family(target) / target[0]
    if folder.exists():
        shutil.rmtree(folder)
    files = list(sources(target))
    for rel, text in files:
        out = folder / "src" / "main" / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text, encoding="utf-8", newline="\n")
    resources = folder / "src" / "main" / "resources"
    shutil.copytree(SOURCE / "resources" / "assets", resources / "assets")
    (resources / "neptuneaudio.mixins.json").write_text(mixins(target, files), encoding="utf-8")
    # Read by NeptuneUpdateChecker
    (resources / "neptuneaudio.properties").write_text(f"version={version(target)}\n", encoding="utf-8")
    if target[1] == "fabric":
        (resources / "fabric.mod.json").write_text(fabric(target), encoding="utf-8")
    else:
        (resources / "META-INF").mkdir()
        toml = "neoforge.mods.toml" if target[1] == "neoforge" and number(target[2]) >= (1, 20, 5) else "mods.toml"
        (resources / "META-INF" / toml).write_text(modstoml(target), encoding="utf-8")
    form = PACKFORMAT[target[2]]
    (resources / "pack.mcmeta").write_text(json.dumps({"pack": {
        "pack_format": form, "description": "NeptuneAudio, woldan wno91x xafterman xaeonn"}}, indent=2) + "\n", encoding="utf-8")
    gradle(target, folder)


def githubjdks():
    """The JDKs of a GitHub runner, their places are in JAVA_HOME_17_X64 and the like."""
    return [Path(home) for key, home in sorted(os.environ.items()) if re.fullmatch(r"JAVA_HOME_\d+_\w+", key)]


def jdk(low=25, high=99):
    homes = [Path(os.environ["JAVA_HOME"])] if os.environ.get("JAVA_HOME") else []
    homes += githubjdks()
    for base in (os.environ.get("ProgramFiles"), "/usr/lib/jvm"):
        if base:
            homes += sorted(Path(base).glob("Eclipse Adoptium/*")) + sorted(Path(base).glob("Java/*")) + sorted(Path(base).glob("*"))
    if os.environ.get("APPDATA"):
        homes += list(Path(os.environ["APPDATA"]).glob(".minecraft/runtime/java-runtime-epsilon/*/java-runtime-epsilon"))
    for home in homes:
        exe = home / "bin" / ("javac.exe" if os.name == "nt" else "javac")
        if exe.is_file():
            found = re.search(r"javac (\d+)", subprocess.run([str(exe), "-version"], capture_output=True, text=True).stdout)
            if found and low <= int(found[1]) <= high:
                return home
    sys.exit("JDK 25 veya yenisi bulunamadı")


PLUGIN_REPOS = {
    "fabric": "https://maven.fabricmc.net/",
    "forge": "https://maven.minecraftforge.net/",
    "legacyforge": "https://maven.neoforged.net/releases",
    "fg6": "https://maven.minecraftforge.net/",
    "neoforge": "https://maven.neoforged.net/releases",
}
PLUGIN_IDS = {
    "fabric": [("net.fabricmc.fabric-loom-remap", LOOM), ("net.fabricmc.fabric-loom", LOOM)],
    "forge": [("net.minecraftforge.gradle", FORGEGRADLE)],
    "legacyforge": [("net.neoforged.moddev.legacyforge", MODDEV)],
    "fg6": [("net.minecraftforge.gradle", FG6), ("org.spongepowered.mixin", MIXINGRADLE)],
    "neoforge": [("net.neoforged.moddev", MODDEV)],
}


def run(kind, group, daemon):
    """Builds one family in its own Gradle build, True when something failed."""
    root = WORK / kind
    root.mkdir(parents=True, exist_ok=True)
    for target in group:
        prepare(target)
    ids = "\n".join(f"        id '{i}' version '{v}'" for i, v in PLUGIN_IDS[kind])
    (root / "settings.gradle").write_text(HEADER + f"""pluginManagement {{
    repositories {{
        maven {{ url = uri('{PLUGIN_REPOS[kind]}') }}
        maven {{ url = uri('https://repo.spongepowered.org/repository/maven-public/') }}
        mavenCentral()
        gradlePluginPortal()
    }}
    plugins {{
{ids}
    }}
}}

rootProject.name = 'NeptuneAudio{kind.capitalize()}'
include {", ".join(repr(t[0]) for t in group)}
""", encoding="utf-8")
    runtimes = [str(p).replace("\\", "/") for p in Path(os.environ.get("APPDATA", "~")).glob(
        ".minecraft/runtime/*/*/*") if (p / "bin").is_dir() and p.name == p.parent.parent.name]
    runtimes += [str(p).replace("\\", "/") for p in (Path.home() / ".gradle" / "neptune-runtimes").glob("*") if (p / "bin").is_dir()]
    runtimes += [str(p).replace("\\", "/") for p in githubjdks()]
    (root / "gradle.properties").write_text("org.gradle.jvmargs=-Xmx2G\norg.gradle.parallel=false\norg.gradle.workers.max=2\n"
                                            f"org.gradle.java.installations.paths={','.join(runtimes).encode('ascii', 'backslashreplace').decode().replace(chr(92) + 'x', chr(92) + 'u00')}\n", encoding="utf-8")
    home = jdk()
    wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["sh", str(ROOT / "gradlew")]
    if kind == "fg6":
        # Its own wrapper on Gradle 8, run by JDK 17
        (root / "gradle" / "wrapper").mkdir(parents=True, exist_ok=True)
        shutil.copy2(ROOT / "gradle" / "wrapper" / "gradle-wrapper.jar", root / "gradle" / "wrapper")
        (root / "gradle" / "wrapper" / "gradle-wrapper.properties").write_text(
            "distributionBase=GRADLE_USER_HOME\ndistributionPath=wrapper/dists\nzipStoreBase=GRADLE_USER_HOME\n"
            f"zipStorePath=wrapper/dists\ndistributionUrl=https\\://services.gradle.org/distributions/gradle-{GRADLE8}-bin.zip\n",
            encoding="utf-8")
        home = jdk(17, 17)
        java = home / "bin" / ("java.exe" if os.name == "nt" else "java")
        wrapper = [str(java), "-cp", str(root / "gradle" / "wrapper" / "gradle-wrapper.jar"), "org.gradle.wrapper.GradleWrapperMain"]
    done = subprocess.run([*wrapper, "-p", str(root), "--daemon" if daemon else "--no-daemon", "--continue",
                           *[f":{t[0]}:build" for t in group]], cwd=root, env={**os.environ, "JAVA_HOME": str(home)})
    return done.returncode != 0


def groups(size=6):
    """Targets of one family together, so a runner needs only the tools of one loader."""
    out = []
    for kind in dict.fromkeys(family(t) for t in TARGETS):
        names = [t[0] for t in TARGETS if family(t) == kind]
        out += [{"name": f"{kind}-{i // size + 1}", "targets": " ".join(names[i:i + size])} for i in range(0, len(names), size)]
    return out


def choose(args):
    """The targets with these names, a text that is no whole name stands for every name that starts with it."""
    names = {t[0] for t in TARGETS}
    return [t for t in TARGETS if not args or any(t[0] == a or (a not in names and t[0].startswith(a)) for a in args)]


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--groups" in sys.argv:
        print(json.dumps(groups()))
        return
    check()
    if "--check" in sys.argv:
        return
    chosen = choose(args)
    if not chosen:
        sys.exit("Böyle bir hedef yok")
    failed = False
    for kind in dict.fromkeys(family(t) for t in chosen):
        failed |= run(kind, [t for t in chosen if family(t) == kind], "--daemon" in sys.argv)
    DIST.mkdir(exist_ok=True)
    made = []
    for target in chosen:
        for old in DIST.glob(f"NeptuneAudio-{VERSION}+{target[1]}-{target[3]}*.jar"):
            if old.name in (f"NeptuneAudio-{version(target)}.jar",):
                old.unlink()
        libs = WORK / family(target) / target[0] / "build" / "libs"
        jars = [j for j in libs.glob("NeptuneAudio-*.jar") if not j.stem.endswith(("-sources", "-dev", "-all"))]
        if len(jars) == 1:
            shutil.copy2(jars[0], DIST)
            made.append(target[0])
    missing = [t[0] for t in chosen if t[0] not in made]
    print(f"Hazır: {len(made)} jar", "" if not missing else f"| Olmadı: {', '.join(missing)}")
    if failed or missing:
        sys.exit(1)


if __name__ == "__main__":
    main()
