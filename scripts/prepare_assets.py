#!/usr/bin/env python3
"""
Menyiapkan aset game untuk APK launcher.

  python scripts/prepare_assets.py --src game_asset --out app/build_assets

Hasil (di --out):
  www/<game>/...      salinan tiap game (folder yang punya index.html) + library bersama di root
  games.json          katalog (id, judul, thumbnail, orientasi)
  thumbs/<game>.png   thumbnail 256x256

Judul/orientasi/penyembunyian game bisa diubah lewat launcher/overrides.json:
  { "nama_folder": { "title": "Judul", "hidden": true, "orientation": "portrait|landscape|any",
                     "thumb": "icons/gambar.png" } }
"""
import argparse
import hashlib
import json
import re
import shutil
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError:  # thumbnail dilewati bila Pillow tidak ada
    Image = None

# Folder/berkas di root yang tidak dibutuhkan launcher (sisa APK/iklan/template).
SKIP_ROOT_DIRS = {"ad-viewer", "dexopt", "loading-html", "plugins", "__MACOSX", ".git"}
SKIP_ROOT_FILES = {"index.html", "cordova.js", "audience_network.dex"}
SHARED_DIRS = {"fonts"}  # dirujuk game lewat ../fonts
JUNK = {".DS_Store", "Thumbs.db"}

ICON_ORDER = [
    ("icons/icon-256.png", "cover"), ("icons/icon-512.png", "cover"), ("icons/icon-128.png", "cover"),
    ("icons/icon.png", "cover"), ("icons/icon.jpg", "cover"), ("icon.png", "cover"), ("icon.jpg", "cover"),
    ("icons/icon-64.png", "cover"),
    # Pola lain yang dipakai banyak game di paket ini (Construct 2/3 "loading-logo",
    # atau game non-Construct dengan "cover"/"favicon" sendiri). "contain" dipakai untuk
    # loading-logo karena biasanya bukan gambar persegi dan akan terpotong jelek bila di-"cover".
    ("icons/loading-logo.png", "contain"), ("icons/loading-logo.jpg", "contain"),
    ("icons/loading-logo.webp", "contain"),
    ("img/cover.png", "cover"), ("img/cover.jpg", "cover"), ("img/cover.webp", "cover"),
    ("images/cover.png", "cover"), ("images/cover.jpg", "cover"), ("images/cover.webp", "cover"),
    ("images/favicon.png", "cover"),
]
FUZZY = re.compile(r"(^|[-_ .])(icon|logo|cover|thumb|thumbnail|preview)([-_ .0-9]|$)", re.I)
# gambar yang jelas bukan ikon game (tombol suara, latar, logo bawaan engine)
EXCLUDE = re.compile(r"sound|music|mute|speaker|audio|volume|bg|background|tile|pattern|loading|"
                     r"construct|c3|button|btn|arrow|setting|pause|close|home|back", re.I)
IMG_EXT = {".png", ".jpg", ".jpeg", ".webp"}
SMALL_WORDS = {"and", "of", "the", "to", "in", "on"}


def pretty(name: str) -> str:
    words = re.sub(r"[_\-]+", " ", name).strip().split()
    out = []
    for i, w in enumerate(words):
        if w.isdigit():
            out.append(w)
        elif i > 0 and w.lower() in SMALL_WORDS:
            out.append(w.lower())
        else:
            out.append(w.capitalize())
    return " ".join(out)


def orientation_of(gdir: Path) -> str:
    mf = gdir / "appmanifest.json"
    if mf.is_file():
        try:
            o = str(json.loads(mf.read_text("utf-8", "ignore")).get("orientation", "")).lower()
            if o.startswith("portrait"):
                return "portrait"
            if o.startswith("landscape"):
                return "landscape"
        except Exception:
            pass
    return "any"


def find_thumb(gdir: Path):
    for rel, mode in ICON_ORDER:
        p = gdir / rel
        if p.is_file():
            return p, mode
    # Sebagian kecil game menamai ikonnya "gi_<nama_folder>.<ext>" di root game (mis.
    # "chess/gi_chess.webp"). Karena nama filenya memuat id game, hampir pasti unik per game
    # (bukan placeholder bersama), jadi aman dicoba juga.
    for ext in ("webp", "png", "jpg"):
        p = gdir / f"gi_{gdir.name}.{ext}"
        if p.is_file():
            return p, "cover"
    # Pencarian samar (nama file mengandung "icon"/"logo") sengaja dimatikan: hasilnya sering
    # berupa latar, tombol suara, atau logo studio. Pakai "thumb" di overrides.json bila perlu.
    return None


def make_thumb(src: Path, dst: Path, mode: str, size: int = 256) -> bool:
    if Image is None:
        return False
    try:
        im = Image.open(src)
        im.load()
        im = im.convert("RGBA")
        if min(im.size) < 24:
            return False
        bg = Image.new("RGBA", (size, size), (30, 34, 48, 255))
        if mode == "cover":
            w, h = im.size
            s = min(w, h)
            l, t = (w - s) // 2, (h - s) // 2
            im = im.crop((l, t, l + s, t + s)).resize((size, size), Image.LANCZOS)
            bg.alpha_composite(im)
        else:
            im.thumbnail((size - 40, size - 40), Image.LANCZOS)
            bg.alpha_composite(im, ((size - im.width) // 2, (size - im.height) // 2))
        dst.parent.mkdir(parents=True, exist_ok=True)
        bg.convert("RGB").save(dst, "PNG", optimize=True)
        return True
    except Exception as e:  # gambar rusak/format aneh -> pakai thumbnail huruf
        print(f"  ! thumbnail gagal ({src}): {e}", file=sys.stderr)
        return False


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", default="game_asset")
    ap.add_argument("--out", default="app/build_assets")
    ap.add_argument("--overrides", default="launcher/overrides.json")
    a = ap.parse_args()

    src, out = Path(a.src), Path(a.out)
    if not src.is_dir():
        print(f"Folder sumber tidak ditemukan: {src}", file=sys.stderr)
        return 1

    # Jika zip diekstrak dengan satu folder pembungkus, masuk satu level.
    kids = [p for p in src.iterdir() if not p.name.startswith(".")]
    if len(kids) == 1 and kids[0].is_dir() and not (kids[0] / "index.html").exists():
        src = kids[0]

    overrides = {}
    ov = Path(a.overrides)
    if ov.is_file():
        overrides = json.loads(ov.read_text("utf-8"))

    if out.exists():
        shutil.rmtree(out)
    www = out / "www"
    www.mkdir(parents=True)

    def ignore(_dir, names):
        return [n for n in names if n in JUNK]

    # library bersama di root (phaser.min.js, jquery.min.js, ...)
    for p in sorted(src.iterdir()):
        if p.is_file() and p.suffix.lower() == ".js" and p.name not in SKIP_ROOT_FILES:
            shutil.copy2(p, www / p.name)
    for d in SHARED_DIRS:
        if (src / d).is_dir():
            shutil.copytree(src / d, www / d, ignore=ignore)

    # hitung gambar kandidat yang sama persis di banyak game (= logo template, bukan ikon game)
    digest_count = {}
    for gdir in (p for p in src.iterdir() if p.is_dir()):
        cand = find_thumb(gdir) if (gdir / "index.html").is_file() else None
        if cand:
            d = hashlib.md5(cand[0].read_bytes()).hexdigest()
            digest_count[d] = digest_count.get(d, 0) + 1

    games, no_thumb = [], []
    for gdir in sorted(p for p in src.iterdir() if p.is_dir()):
        name = gdir.name
        if name in SKIP_ROOT_DIRS or name in SHARED_DIRS or name.startswith("."):
            continue
        if not (gdir / "index.html").is_file():
            continue
        ovr = overrides.get(name, {})
        if ovr.get("hidden"):
            continue

        shutil.copytree(gdir, www / name, ignore=ignore)

        thumb_rel = None
        picked = None
        if ovr.get("thumb") and (gdir / ovr["thumb"]).is_file():
            picked = (gdir / ovr["thumb"], "cover")
        else:
            picked = find_thumb(gdir)
            if picked and digest_count.get(hashlib.md5(picked[0].read_bytes()).hexdigest(), 0) > 1:
                picked = None
        if picked and make_thumb(picked[0], out / "thumbs" / f"{name}.png", picked[1]):
            thumb_rel = f"thumbs/{name}.png"
        else:
            no_thumb.append(name)

        games.append({
            "id": name,
            "title": ovr.get("title") or pretty(name),
            "thumb": thumb_rel,
            "orientation": ovr.get("orientation") or orientation_of(gdir),
        })

    games.sort(key=lambda g: g["title"].lower())
    (out / "games.json").write_text(
        json.dumps({"games": games}, ensure_ascii=False, indent=1), encoding="utf-8")

    size_mb = sum(f.stat().st_size for f in www.rglob("*") if f.is_file()) / 1048576
    print(f"{len(games)} game, {size_mb:.0f} MB di {www}")
    print(f"thumbnail: {len(games) - len(no_thumb)} gambar, {len(no_thumb)} memakai huruf")
    if not games:
        print("Tidak ada game (folder dengan index.html) ditemukan.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
