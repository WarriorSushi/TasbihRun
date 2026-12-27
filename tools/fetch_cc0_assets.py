#!/usr/bin/env python3
"""
Fetches real, verified CC0 1.0 Universal (Public Domain) PBR textures, 3D props,
and animated humanoid character rig for Tasbih Run: Mindful Dhikr.

Sources:
1. ambientCG (https://ambientcg.com) — Lennart Demes — CC0 1.0 Universal
   - Travertine003 (1K PNG): Andalusian horseshoe arch colonnades & carved stone
   - Marble012 (1K PNG): Cream/ivory courtyard marble walkways
   - Ground054 (1K PNG): Wind-rippled desert sand dunes
   - Wood066 (1K PNG): Olive wood tasbih bead & architectural accents
   - Metal034 (1K PNG): Brushed brass lanterns, finials, medallion & bead caps
2. Poly Haven (https://polyhaven.com) — CC0 1.0 Universal
   - sandstone_blocks_05 (1K PNG): Weathered desert sandstone causeway & monumental arch
   - bark_brown_02 (1K PNG): Natural date palm & olive tree trunk bark
   - Lantern_01 (1K glTF): CC0 3D brass lantern prop & PBR textures
   - shrub_02 (1K glTF): CC0 3D garden shrub foliage & PBR textures
3. KhronosGroup/glTF-Sample-Assets — Microsoft / sbtron / Frank Galligan — CC0 1.0 Universal
   - Lantern.glb: CC0 3D hanging lantern & bracket prop
4. mintdotgg/free-animated-3d-characters — Mint.gg — CC0 1.0 Universal
   - low-poly-soldier.glb: CC0 rigged humanoid skeleton with Run, Jump, Walk, Idle animations
"""

import concurrent.futures
import hashlib
import json
import os
import urllib.request
import zipfile
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
CACHE_DIR = ROOT_DIR / "tools" / "cc0_cache"
TEX_DIR = CACHE_DIR / "textures"
PROP_DIR = CACHE_DIR / "props"
RIG_DIR = CACHE_DIR / "rigs"

USER_AGENT = "Mozilla/5.0 (TasbihRun-CC0-AssetPipeline/1.0)"

AMBIENTCG_PACKS = [
    {
        "id": "Travertine003",
        "url": "https://ambientcg.com/get?file=Travertine003_1K-PNG.zip",
        "page": "https://ambientcg.com/view?id=Travertine003",
        "author": "Lennart Demes (ambientCG)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
        "keep_suffixes": ["_Color.png", "_NormalGL.png", "_Roughness.png"],
    },
    {
        "id": "Marble012",
        "url": "https://ambientcg.com/get?file=Marble012_1K-PNG.zip",
        "page": "https://ambientcg.com/view?id=Marble012",
        "author": "Lennart Demes (ambientCG)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
        "keep_suffixes": ["_Color.png", "_NormalGL.png", "_Roughness.png"],
    },
    {
        "id": "Ground054",
        "url": "https://ambientcg.com/get?file=Ground054_1K-PNG.zip",
        "page": "https://ambientcg.com/view?id=Ground054",
        "author": "Lennart Demes (ambientCG)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
        "keep_suffixes": ["_Color.png", "_NormalGL.png", "_Roughness.png"],
    },
    {
        "id": "Wood066",
        "url": "https://ambientcg.com/get?file=Wood066_1K-PNG.zip",
        "page": "https://ambientcg.com/view?id=Wood066",
        "author": "Lennart Demes (ambientCG)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
        "keep_suffixes": ["_Color.png", "_NormalGL.png", "_Roughness.png"],
    },
    {
        "id": "Metal034",
        "url": "https://ambientcg.com/get?file=Metal034_1K-PNG.zip",
        "page": "https://ambientcg.com/view?id=Metal034",
        "author": "Lennart Demes (ambientCG)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
        "keep_suffixes": ["_Color.png", "_NormalGL.png", "_Roughness.png", "_Metalness.png"],
    },
]

POLYHAVEN_TEXTURES = [
    {
        "id": "sandstone_blocks_05",
        "page": "https://polyhaven.com/a/sandstone_blocks_05",
        "api": "https://api.polyhaven.com/files/sandstone_blocks_05",
        "author": "Poly Haven Contributors",
        "license": "CC0 1.0 Universal",
        "license_url": "https://polyhaven.com/license",
    },
    {
        "id": "bark_brown_02",
        "page": "https://polyhaven.com/a/bark_brown_02",
        "api": "https://api.polyhaven.com/files/bark_brown_02",
        "author": "Poly Haven Contributors",
        "license": "CC0 1.0 Universal",
        "license_url": "https://polyhaven.com/license",
    },
]

POLYHAVEN_MODELS = [
    {
        "id": "Lantern_01",
        "page": "https://polyhaven.com/a/Lantern_01",
        "api": "https://api.polyhaven.com/files/Lantern_01",
        "author": "Poly Haven Contributors",
        "license": "CC0 1.0 Universal",
        "license_url": "https://polyhaven.com/license",
    },
    {
        "id": "shrub_02",
        "page": "https://polyhaven.com/a/shrub_02",
        "api": "https://api.polyhaven.com/files/shrub_02",
        "author": "Poly Haven Contributors",
        "license": "CC0 1.0 Universal",
        "license_url": "https://polyhaven.com/license",
    },
]

DIRECT_ASSETS = [
    {
        "id": "khronos_lantern_glb",
        "dest": PROP_DIR / "khronos_lantern" / "Lantern.glb",
        "url": "https://raw.githubusercontent.com/KhronosGroup/glTF-Sample-Assets/main/Models/Lantern/glTF-Binary/Lantern.glb",
        "page": "https://github.com/KhronosGroup/glTF-Sample-Assets/tree/main/Models/Lantern",
        "author": "Microsoft (sbtron), Frank Galligan",
        "license": "CC0 1.0 Universal",
        "license_url": "https://creativecommons.org/publicdomain/zero/1.0/legalcode",
    },
    {
        "id": "mintdotgg_humanoid_rig_glb",
        "dest": RIG_DIR / "low-poly-soldier.glb",
        "url": "https://raw.githubusercontent.com/mintdotgg/free-animated-3d-characters/main/characters/low-poly-soldier.glb",
        "page": "https://github.com/mintdotgg/free-animated-3d-characters",
        "author": "Mint.gg (mintdotgg)",
        "license": "CC0 1.0 Universal",
        "license_url": "https://raw.githubusercontent.com/mintdotgg/free-animated-3d-characters/main/LICENSE",
    },
]


def download_bytes(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read()


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def fetch_ambientcg_pack(pack: dict) -> dict:
    out_dir = TEX_DIR / pack["id"]
    out_dir.mkdir(parents=True, exist_ok=True)
    expected_files = []
    # Check if already extracted
    existing = list(out_dir.glob("*.png"))
    if len(existing) >= len(pack["keep_suffixes"]):
        print(f"[SKIP] ambientCG {pack['id']} already cached ({len(existing)} maps)")
        return {
            **pack,
            "files": [str(p.relative_to(ROOT_DIR)) for p in sorted(existing)],
        }

    print(f"[GET]  ambientCG {pack['id']} -> {pack['url']}")
    raw_zip = out_dir / f"{pack['id']}.zip"
    raw_zip.write_bytes(download_bytes(pack["url"]))
    with zipfile.ZipFile(raw_zip, "r") as zf:
        for member in zf.namelist():
            if any(member.endswith(sfx) for sfx in pack["keep_suffixes"]):
                target = out_dir / os.path.basename(member)
                target.write_bytes(zf.read(member))
                expected_files.append(target)
    # Remove zip archive immediately to keep cc0_cache lightweight
    raw_zip.unlink(missing_ok=True)
    print(f"[DONE] ambientCG {pack['id']} extracted {len(expected_files)} maps")
    return {
        **pack,
        "files": [str(p.relative_to(ROOT_DIR)) for p in sorted(expected_files)],
    }


def fetch_polyhaven_texture(item: dict) -> dict:
    out_dir = TEX_DIR / item["id"]
    out_dir.mkdir(parents=True, exist_ok=True)
    meta = json.loads(download_bytes(item["api"]).decode("utf-8"))
    saved = []
    channel_map = {
        "Diffuse": "Color",
        "nor_gl": "NormalGL",
        "Rough": "Roughness",
    }
    for ph_key, suffix in channel_map.items():
        if ph_key in meta and "1k" in meta[ph_key] and "png" in meta[ph_key]["1k"]:
            url = meta[ph_key]["1k"]["png"]["url"]
            dest = out_dir / f"{item['id']}_{suffix}.png"
            if not dest.exists() or dest.stat().st_size == 0:
                print(f"[GET]  Poly Haven {item['id']} {suffix} -> {url}")
                dest.write_bytes(download_bytes(url))
            saved.append(dest)
    print(f"[DONE] Poly Haven texture {item['id']} ({len(saved)} maps)")
    return {
        **item,
        "files": [str(p.relative_to(ROOT_DIR)) for p in sorted(saved)],
    }


def fetch_polyhaven_model(item: dict) -> dict:
    out_dir = PROP_DIR / item["id"]
    out_dir.mkdir(parents=True, exist_ok=True)
    meta = json.loads(download_bytes(item["api"]).decode("utf-8"))
    gltf_info = meta["gltf"]["1k"]["gltf"]
    gltf_url = gltf_info["url"]
    gltf_dest = out_dir / os.path.basename(gltf_url)
    saved = []
    if not gltf_dest.exists() or gltf_dest.stat().st_size == 0:
        print(f"[GET]  Poly Haven 3D model {item['id']} -> {gltf_url}")
        gltf_dest.write_bytes(download_bytes(gltf_url))
    saved.append(gltf_dest)

    for rel_path, inc_meta in gltf_info.get("include", {}).items():
        inc_dest = out_dir / rel_path
        inc_dest.parent.mkdir(parents=True, exist_ok=True)
        if not inc_dest.exists() or inc_dest.stat().st_size == 0:
            inc_dest.write_bytes(download_bytes(inc_meta["url"]))
        saved.append(inc_dest)
    print(f"[DONE] Poly Haven 3D model {item['id']} ({len(saved)} files)")
    return {
        **item,
        "gltf_entry": str(gltf_dest.relative_to(ROOT_DIR)),
        "files": [str(p.relative_to(ROOT_DIR)) for p in sorted(saved)],
    }


def fetch_direct_asset(item: dict) -> dict:
    dest: Path = item["dest"]
    dest.parent.mkdir(parents=True, exist_ok=True)
    if not dest.exists() or dest.stat().st_size == 0:
        print(f"[GET]  {item['id']} -> {item['url']}")
        dest.write_bytes(download_bytes(item["url"]))
    else:
        print(f"[SKIP] {item['id']} already cached ({dest.stat().st_size} bytes)")
    return {
        "id": item["id"],
        "url": item["url"],
        "page": item["page"],
        "author": item["author"],
        "license": item["license"],
        "license_url": item["license_url"],
        "sha256": sha256_file(dest),
        "bytes": dest.stat().st_size,
        "files": [str(dest.relative_to(ROOT_DIR))],
    }


def main() -> None:
    for d in (CACHE_DIR, TEX_DIR, PROP_DIR, RIG_DIR):
        d.mkdir(parents=True, exist_ok=True)

    results = {"textures": [], "props": [], "rigs": []}

    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        acg_futs = [pool.submit(fetch_ambientcg_pack, p) for p in AMBIENTCG_PACKS]
        pht_futs = [pool.submit(fetch_polyhaven_texture, t) for t in POLYHAVEN_TEXTURES]
        phm_futs = [pool.submit(fetch_polyhaven_model, m) for m in POLYHAVEN_MODELS]
        dir_futs = [pool.submit(fetch_direct_asset, a) for a in DIRECT_ASSETS]

        for f in acg_futs + pht_futs:
            results["textures"].append(f.result())
        for f in phm_futs:
            results["props"].append(f.result())
        for f in dir_futs:
            res = f.result()
            if "rig" in res["id"]:
                results["rigs"].append(res)
            else:
                results["props"].append(res)

    manifest_path = CACHE_DIR / "fetch_manifest.json"
    manifest_path.write_text(json.dumps(results, indent=2), encoding="utf-8")
    print(f"\nAll CC0 assets fetched cleanly! Manifest written to {manifest_path}")


if __name__ == "__main__":
    main()
