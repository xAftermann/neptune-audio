# Neptune Shader
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Publishes a version on GitHub: python tools/release.py 1.0.1

Needs a clean commit, a pushed branch, every jar of the version in dist and a section for the version in CHANGELOG.md."""
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def run(*args):
    done = subprocess.run(args, cwd=ROOT, capture_output=True, text=True, encoding="utf-8")
    if done.returncode:
        sys.exit(f"{' '.join(args[:3])}: {done.stderr.strip()}")
    return done.stdout.strip()


def main():
    if len(sys.argv) != 2 or not re.fullmatch(r"\d+\.\d+\.\d+", sys.argv[1]):
        sys.exit("Kullanım: python tools/release.py 1.0.1")
    version = sys.argv[1]
    log = (ROOT / "CHANGELOG.md").read_text("utf-8")
    notes = re.search(rf"^## {re.escape(version)}\n(.*?)(?=^## |\Z)", log, re.M | re.S)
    if not notes or not notes[1].strip():
        sys.exit(f"CHANGELOG.md içinde {version} bölümü yok")
    if run("git", "status", "--porcelain"):
        sys.exit("Kaydedilmemiş değişiklik var")
    run("git", "fetch", "origin")
    if run("git", "rev-parse", "HEAD") != run("git", "rev-parse", "@{u}"):
        sys.exit("Dal GitHub'daki ile aynı değil, önce gönder")
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import buildmod
    files = [ROOT / "dist" / f"NeptuneAudio-{buildmod.version(t)}.jar" for t in buildmod.TARGETS]
    missing = [f.name for f in files if not f.is_file()]
    if buildmod.VERSION != version or missing:
        sys.exit("dist içinde bu sürümün bütün jarları olmalı: " + ", ".join(missing[:5]))
    print(run("gh", "release", "create", f"v{version}", *map(str, files), "--target", run("git", "rev-parse", "HEAD"),
              "--title", f"NeptuneAudio {version}", "--notes", notes[1].strip()))


if __name__ == "__main__":
    main()
