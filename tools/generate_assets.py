#!/usr/bin/env python3
"""
Art-Directed PBR 3D Assembly Pipeline for Tasbih Run: Mindful Dhikr (Blender 5.3.1).

Crafted 1:1 to match the approved Direction B concept art (zone_1..zone_4):
- Heroic 7.5-head athletic human runner built directly on Three.js/Mixamo `Xbot.glb`
  (real motion-captured `run`, `walk`, `idle` animations!), keeping its smooth anatomical
  human limbs dressed in cream tunic, pleated trousers, leather boots, 100% faceless
  draped sapphire-indigo hood & cowl, and billowing asymmetric gold-trimmed cape!
- Bright, airy warm cream-limestone (`#EADCC5`) Andalusian horseshoe/pointed colonnades,
  turned classical stone balustrades, luminous cream-marble inlaid walkways, brightened
  Quaternius CC0 olive trees, cypresses, oasis palms & bushes, sculpted tiered fountains,
  and ornate foreground Poly Haven `Lantern_01` brass hanging lanterns!

Run via:
  /opt/homebrew/bin/blender --background --python tools/generate_assets.py
"""

import json
import math
import os
import struct

import bmesh
import bpy
import numpy as np
from mathutils import Euler, Matrix, Vector

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE_TEX = os.path.join(ROOT, "tools", "cc0_cache", "textures")
CACHE_LANTERN = os.path.join(ROOT, "tools", "cc0_cache", "props", "Lantern_01", "Lantern_01_1k.gltf")
COMM_XBOT = os.path.join(ROOT, "tools", "cc0_community", "humanoid", "Xbot.glb")
COMM_UAL = os.path.join(ROOT, "tools", "cc0_community", "quaternius_ual", "UAL_Standard.gltf")
COMM_QENV = os.path.join(ROOT, "tools", "cc0_community", "quaternius_env")
GEN_TEX_DIR = os.path.join(ROOT, "tools", "cc0_cache", "processed_textures_v3")
OUT_MODELS = os.path.join(ROOT, "app", "src", "main", "assets", "models")

os.makedirs(OUT_MODELS, exist_ok=True)
os.makedirs(GEN_TEX_DIR, exist_ok=True)

BAY_LEN = 12.0


def reset_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def set_smooth(obj, smooth=True):
    if obj.type != "MESH":
        return
    mesh = obj.data
    vals = [smooth] * len(mesh.polygons)
    if vals:
        mesh.polygons.foreach_set("use_smooth", vals)
    mesh.update()


def box_uv_project(obj, scale=0.40):
    mesh = obj.data
    if not mesh.uv_layers:
        mesh.uv_layers.new(name="UVMap")
    uv_layer = mesh.uv_layers.active.data
    verts = mesh.vertices
    for poly in mesh.polygons:
        n = poly.normal
        ax, ay, az = abs(n.x), abs(n.y), abs(n.z)
        for loop_idx in poly.loop_indices:
            co = verts[mesh.loops[loop_idx].vertex_index].co
            if az >= ax and az >= ay:
                u, v = co.x * scale, co.y * scale
            elif ax >= ay and ax >= az:
                u, v = co.y * scale, co.z * scale
            else:
                u, v = co.x * scale, co.z * scale
            uv_layer[loop_idx].uv = (u, v)


def load_brightened_image(src_path, out_name, size=512, is_data=False, lift=(1.0, 1.0, 1.0), bias=(0.0, 0.0, 0.0)):
    """Loads a CC0 PNG texture, optionally lifts brightness/warmth to match bright Andalusian limestone."""
    cached = os.path.join(GEN_TEX_DIR, out_name)
    if not os.path.exists(cached):
        img = bpy.data.images.load(src_path, check_existing=False)
        img.scale(size, size)
        if not is_data and (lift != (1.0, 1.0, 1.0) or bias != (0.0, 0.0, 0.0)):
            arr = np.empty(size * size * 4, dtype=np.float32)
            img.pixels.foreach_get(arr)
            arr = arr.reshape((size, size, 4))
            for c in range(3):
                arr[:, :, c] = np.clip(arr[:, :, c] * lift[c] + bias[c], 0.0, 1.0)
            img.pixels.foreach_set(arr.ravel())
        img.filepath_raw = cached
        img.file_format = "PNG"
        img.save()
        bpy.data.images.remove(img)
    img = bpy.data.images.load(cached, check_existing=True)
    if is_data:
        img.colorspace_settings.name = "Non-Color"
    return img


def generate_inlaid_marble_tile_texture(src_marble_color, out_name, style="diamond", size=512):
    """Luminous sunlit cream-marble walkway with refined warm-tan Andalusian diamond/star inlay."""
    cached = os.path.join(GEN_TEX_DIR, out_name)
    if not os.path.exists(cached):
        src = bpy.data.images.load(src_marble_color, check_existing=False)
        src.scale(size, size)
        arr = np.empty(size * size * 4, dtype=np.float32)
        src.pixels.foreach_get(arr)
        arr = arr.reshape((size, size, 4))
        bpy.data.images.remove(src)

        # Bright luminous cream-ivory marble matching the reference image!
        arr[:, :, 0] = np.clip(arr[:, :, 0] * 0.42 + 0.56, 0.0, 1.0)
        arr[:, :, 1] = np.clip(arr[:, :, 1] * 0.40 + 0.52, 0.0, 1.0)
        arr[:, :, 2] = np.clip(arr[:, :, 2] * 0.38 + 0.44, 0.0, 1.0)

        yy, xx = np.mgrid[0:size, 0:size]
        u = (xx.astype(np.float32) / size) * 2.0 - 1.0
        v = (yy.astype(np.float32) / size) * 2.0 - 1.0
        au, av = np.abs(u), np.abs(v)

        grout = (au > 0.978) | (av > 0.978)
        if style == "star":
            sq1 = np.maximum(au, av)
            ur = (u + v) * 0.70710678
            vr = (u - v) * 0.70710678
            sq2 = np.maximum(np.abs(ur), np.abs(vr))
            star_dist = np.minimum(sq1, sq2)
            band = (np.abs(star_dist - 0.56) < 0.026) | (np.abs(sq1 - 0.87) < 0.020) | (np.abs(star_dist - 0.24) < 0.020)
        elif style == "diamond":
            # Exact reference diamond-and-border cream marble pattern from media_1798353556604_0fb81958.jpg!
            diag = np.abs(au + av - 1.0) < 0.028
            inner_frame = (np.abs(au - 0.86) < 0.022) | (np.abs(av - 0.86) < 0.022)
            cross = (au < 0.012) | (av < 0.012)
            band = diag | inner_frame
            grout = grout | cross
        else:
            band = (np.abs(au - 0.88) < 0.020) | (np.abs(av - 0.88) < 0.020)

        inlay_color = np.array([0.78, 0.69, 0.56], dtype=np.float32)
        grout_color = np.array([0.65, 0.57, 0.47], dtype=np.float32)
        arr[band, :3] = arr[band, :3] * 0.35 + inlay_color * 0.65
        arr[grout, :3] = arr[grout, :3] * 0.45 + grout_color * 0.55

        out_img = bpy.data.images.new(out_name, width=size, height=size, alpha=True)
        out_img.pixels.foreach_set(arr.ravel())
        out_img.filepath_raw = cached
        out_img.file_format = "PNG"
        out_img.save()
        bpy.data.images.remove(out_img)

    return bpy.data.images.load(cached, check_existing=True)


def make_pbr_material(
    name,
    color_img=None,
    normal_img=None,
    base_color=(0.90, 0.84, 0.74, 1.0),
    metallic=0.0,
    roughness=0.45,
    emission_color=None,
    emission_strength=0.0,
    double_sided=False,
):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    mat.use_backface_culling = not double_sided
    nt = mat.node_tree
    bsdf = nt.nodes.get("Principled BSDF")
    bsdf.inputs["Metallic"].default_value = metallic
    bsdf.inputs["Roughness"].default_value = roughness

    if color_img is not None:
        tex = nt.nodes.new("ShaderNodeTexImage")
        tex.image = color_img
        nt.links.new(tex.outputs["Color"], bsdf.inputs["Base Color"])
    else:
        bsdf.inputs["Base Color"].default_value = base_color

    if normal_img is not None:
        ntex = nt.nodes.new("ShaderNodeTexImage")
        ntex.image = normal_img
        nmap = nt.nodes.new("ShaderNodeNormalMap")
        nmap.inputs["Strength"].default_value = 0.32
        nt.links.new(ntex.outputs["Color"], nmap.inputs["Color"])
        nt.links.new(nmap.outputs["Normal"], bsdf.inputs["Normal"])

    if emission_color is not None and emission_strength > 0.0:
        bsdf.inputs["Emission Color"].default_value = emission_color
        bsdf.inputs["Emission Strength"].default_value = emission_strength

    return mat


def create_material_library():
    m_color = os.path.join(CACHE_TEX, "Marble012", "Marble012_1K-PNG_Color.png")
    m_norm = os.path.join(CACHE_TEX, "Marble012", "Marble012_1K-PNG_NormalGL.png")
    t_color = os.path.join(CACHE_TEX, "Travertine003", "Travertine003_1K-PNG_Color.png")
    t_norm = os.path.join(CACHE_TEX, "Travertine003", "Travertine003_1K-PNG_NormalGL.png")
    s_color = os.path.join(CACHE_TEX, "sandstone_blocks_05", "sandstone_blocks_05_Color.png")
    s_norm = os.path.join(CACHE_TEX, "sandstone_blocks_05", "sandstone_blocks_05_NormalGL.png")
    g_color = os.path.join(CACHE_TEX, "Ground054", "Ground054_1K-PNG_Color.png")
    g_norm = os.path.join(CACHE_TEX, "Ground054", "Ground054_1K-PNG_NormalGL.png")
    w_color = os.path.join(CACHE_TEX, "Wood066", "Wood066_1K-PNG_Color.png")
    w_norm = os.path.join(CACHE_TEX, "Wood066", "Wood066_1K-PNG_NormalGL.png")
    met_norm = os.path.join(CACHE_TEX, "Metal034", "Metal034_1K-PNG_NormalGL.png")

    marble_star_img = generate_inlaid_marble_tile_texture(m_color, "marble_star_bright.png", "star", 512)
    marble_diamond_img = generate_inlaid_marble_tile_texture(m_color, "marble_diamond_bright.png", "diamond", 512)
    marble_ivory_img = generate_inlaid_marble_tile_texture(m_color, "marble_ivory_bright.png", "ivory", 512)

    marble_norm_img = load_brightened_image(m_norm, "marble_norm.png", 512, is_data=True)
    # Bright luminous Andalusian cream limestone (NOT dark brown-grey!)
    limestone_bright_img = load_brightened_image(t_color, "limestone_cream_bright.png", 512, lift=(0.45, 0.43, 0.38), bias=(0.50, 0.45, 0.38))
    limestone_warm_img = load_brightened_image(t_color, "limestone_warm.png", 512, lift=(0.48, 0.45, 0.40), bias=(0.43, 0.38, 0.31))
    trav_norm_img = load_brightened_image(t_norm, "trav_norm.png", 512, is_data=True)
    sand_bright_img = load_brightened_image(s_color, "sandstone_sunlit.png", 512, lift=(0.68, 0.62, 0.52), bias=(0.30, 0.25, 0.17))
    sand_norm_img = load_brightened_image(s_norm, "sand_norm.png", 512, is_data=True)
    terracotta_img = load_brightened_image(t_color, "terracotta_path.png", 512, lift=(0.76, 0.42, 0.28), bias=(0.24, 0.10, 0.06))
    sand_trail_img = load_brightened_image(s_color, "desert_trail.png", 512, lift=(0.82, 0.62, 0.38), bias=(0.20, 0.14, 0.07))
    dune_bright_img = load_brightened_image(g_color, "dune_golden.png", 512, lift=(0.78, 0.62, 0.42), bias=(0.30, 0.21, 0.11))
    dune_norm_img = load_brightened_image(g_norm, "dune_norm.png", 512, is_data=True)
    wood_color_img = load_brightened_image(w_color, "wood_color.png", 512)
    wood_norm_img = load_brightened_image(w_norm, "wood_norm.png", 512, is_data=True)
    metal_norm_img = load_brightened_image(met_norm, "metal_norm.png", 512, is_data=True)

    return {
        "marble_star": make_pbr_material("MarbleStarFloor", marble_star_img, marble_norm_img, roughness=0.20),
        "marble_diamond": make_pbr_material("MarbleDiamondFloor", marble_diamond_img, marble_norm_img, roughness=0.20),
        "marble_ivory": make_pbr_material("MarbleIvoryFloor", marble_ivory_img, marble_norm_img, roughness=0.16),
        "terracotta_path": make_pbr_material("TerracottaGardenPath", terracotta_img, marble_norm_img, roughness=0.44),
        "desert_trail": make_pbr_material("DesertCaravanTrail", sand_trail_img, sand_norm_img, roughness=0.66),
        "emerald_inlay": make_pbr_material("EmeraldJadeInlay", base_color=(0.09, 0.42, 0.33, 1.0), roughness=0.22),
        "limestone": make_pbr_material("AndalusianLimestone", limestone_bright_img, trav_norm_img, roughness=0.46),
        "limestone_warm": make_pbr_material("AndalusianLimestoneWarm", limestone_warm_img, trav_norm_img, roughness=0.52),
        "sandstone": make_pbr_material("SandstoneBlocks", sand_bright_img, sand_norm_img, roughness=0.58),
        "desert_dune": make_pbr_material("DesertSandDune", dune_bright_img, dune_norm_img, roughness=0.80, double_sided=True),
        "pool_basin": make_pbr_material("PoolBasinDark", base_color=(0.04, 0.08, 0.13, 1.0), roughness=0.72),
        "brass": make_pbr_material("AntiqueBrass", None, metal_norm_img, base_color=(0.76, 0.56, 0.25, 1.0), metallic=0.84, roughness=0.28),
        "wrought_iron": make_pbr_material("WroughtIron", base_color=(0.20, 0.16, 0.12, 1.0), metallic=0.75, roughness=0.42),
        "lantern_glow": make_pbr_material(
            "LanternGlow",
            base_color=(1.0, 0.72, 0.28, 1.0),
            roughness=0.22,
            emission_color=(1.0, 0.64, 0.20, 1.0),
            emission_strength=3.6,
        ),
        "garden_grass": make_pbr_material("GardenGrass", base_color=(0.16, 0.40, 0.20, 1.0), roughness=0.78, double_sided=True),
        "olive_foliage": make_pbr_material("OliveFoliage", base_color=(0.28, 0.42, 0.26, 1.0), roughness=0.74),
        "cypress_foliage": make_pbr_material("CypressFoliage", base_color=(0.15, 0.32, 0.19, 1.0), roughness=0.76),
        "palm_foliage": make_pbr_material("PalmFoliage", base_color=(0.24, 0.44, 0.20, 1.0), roughness=0.68, double_sided=True),
        "bark_warm": make_pbr_material("TreeBarkWarm", base_color=(0.34, 0.26, 0.19, 1.0), roughness=0.86),
        "soil": make_pbr_material("GardenSoil", base_color=(0.22, 0.17, 0.12, 1.0), roughness=0.92),
        "water_fountain": make_pbr_material("FountainWater", base_color=(0.18, 0.62, 0.68, 1.0), metallic=0.18, roughness=0.05),
        "wood": make_pbr_material("OliveWood", wood_color_img, wood_norm_img, roughness=0.40),
    }


def import_community_mesh(
    filepath,
    target_height=None,
    scale_xyz=None,
    loc_xyz=(0, 0, 0),
    rot_xyz=(0, 0, 0),
    override_mat=None,
    foliage_mat=None,
    bark_mat=None,
    uv_scale=0.38,
):
    before = set(bpy.data.objects)
    bpy.ops.import_scene.gltf(filepath=filepath)
    imported = [o for o in bpy.data.objects if o not in before]
    meshes = [o for o in imported if o.type == "MESH"]
    if not meshes:
        return None

    bpy.context.view_layer.update()
    for o in meshes:
        wm = o.matrix_world.copy()
        o.parent = None
        o.matrix_world = wm
    for o in imported:
        if o.type != "MESH":
            bpy.data.objects.remove(o, do_unlink=True)

    bpy.ops.object.select_all(action="DESELECT")
    for o in meshes:
        o.select_set(True)
    bpy.context.view_layer.objects.active = meshes[0]
    if len(meshes) > 1:
        bpy.ops.object.join()
    obj = bpy.context.view_layer.objects.active

    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    verts = obj.data.vertices
    xs = [v.co.x for v in verts]
    ys = [v.co.y for v in verts]
    zs = [v.co.z for v in verts]
    cx = (min(xs) + max(xs)) * 0.5
    cy = (min(ys) + max(ys)) * 0.5
    min_z = min(zs)
    h = max(0.001, max(zs) - min_z)
    for v in verts:
        v.co.x -= cx
        v.co.y -= cy
        v.co.z -= min_z
    obj.data.update()

    obj.rotation_mode = "XYZ"
    if target_height is not None:
        s = target_height / h
        obj.scale = Vector((s, s, s))
    elif scale_xyz is not None:
        obj.scale = Vector(scale_xyz)
    obj.rotation_euler = Euler(rot_xyz, "XYZ")
    obj.location = Vector(loc_xyz)

    if override_mat is not None:
        obj.data.materials.clear()
        obj.data.materials.append(override_mat)
        bpy.ops.object.select_all(action="DESELECT")
        obj.select_set(True)
        bpy.context.view_layer.objects.active = obj
        bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)
        box_uv_project(obj, scale=uv_scale)
    elif foliage_mat is not None or bark_mat is not None:
        # Brighten Quaternius tree foliage/bark so trees never look pitch black!
        for idx, slot in enumerate(obj.material_slots):
            mname = (slot.material.name if slot.material else "").lower()
            if ("wood" in mname or "trunk" in mname or "bark" in mname) and bark_mat is not None:
                obj.data.materials[idx] = bark_mat
            elif ("green" in mname or "leaf" in mname or "leaves" in mname or "foliage" in mname) and foliage_mat is not None:
                obj.data.materials[idx] = foliage_mat

    set_smooth(obj, True)
    return obj


def add_box(name, size_xyz, loc_xyz, mat, uv_scale=0.35):
    mesh = bpy.data.meshes.new(name)
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size_xyz), verts=bm.verts)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    obj.location = Vector(loc_xyz)
    obj.data.materials.append(mat)
    bpy.context.collection.objects.link(obj)
    box_uv_project(obj, scale=uv_scale)
    return obj


def add_cylinder(name, r1, r2, depth, segs, loc_xyz, mat, smooth=True):
    mesh = bpy.data.meshes.new(name)
    bm = bmesh.new()
    bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=segs, radius1=r1, radius2=r2, depth=depth)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    obj.location = Vector(loc_xyz)
    obj.data.materials.append(mat)
    bpy.context.collection.objects.link(obj)
    set_smooth(obj, smooth)
    box_uv_project(obj, scale=0.45)
    return obj


def add_classical_baluster_section(name_prefix, x, y_center, length_y, mats):
    """Delicate classical Andalusian turned stone balustrade matching media_1798353556604_0fb81958.jpg!"""
    add_box(f"{name_prefix}_Plinth", (0.36, length_y, 0.22), (x, y_center, 0.11), mats["limestone"], 0.45)
    add_box(f"{name_prefix}_Rail", (0.40, length_y, 0.14), (x, y_center, 0.88), mats["limestone"], 0.45)

    # Turned vase-shaped classical balusters spaced smoothly along Y
    count = max(2, int(length_y / 0.44))
    step = length_y / count
    for i in range(count):
        by = (y_center - length_y * 0.5) + (i + 0.5) * step
        if i == 0 or i == count - 1:
            # Carved square corner newel pier
            add_box(f"{name_prefix}_Pier_{i}", (0.38, 0.36, 0.94), (x, by, 0.47), mats["limestone"], 0.45)
        else:
            # Graceful vase-turned baluster (lower bulb -> slim waist -> upper neck)
            add_cylinder(f"{name_prefix}_BalB_{i}", 0.085, 0.105, 0.22, 10, (x, by, 0.33), mats["limestone"])
            add_cylinder(f"{name_prefix}_BalM_{i}", 0.105, 0.055, 0.22, 10, (x, by, 0.55), mats["limestone"])
            add_cylinder(f"{name_prefix}_BalT_{i}", 0.055, 0.085, 0.16, 10, (x, by, 0.74), mats["limestone"])


def add_andalusian_arch_bay(name_prefix, x_center, y_center, span_y, thickness_x, spring_z, top_z, mat, pointed=False):
    """Crisp, airy bright cream-limestone Andalusian horseshoe or pointed arch bay along Y."""
    half_span = span_y * 0.5
    arch_r = half_span * 0.80
    segs = 22

    mesh = bpy.data.meshes.new(f"{name_prefix}_ArchWall")
    bm = bmesh.new()
    curve_pts = []
    if pointed:
        half_s = segs // 2
        off = arch_r * 0.36
        R = arch_r + off
        apex_a = math.acos(off / R)
        left_pts = []
        for i in range(half_s + 1):
            u = i / half_s
            a = math.pi - u * (math.pi - apex_a)
            cy = off + math.cos(a) * R
            cz = spring_z + math.sin(a) * R * 0.90
            left_pts.append((cy, min(top_z - 0.36, cz)))
        for cy, cz in left_pts:
            curve_pts.append((y_center + cy, cz))
        for cy, cz in reversed(left_pts[:-1]):
            curve_pts.append((y_center - cy, cz))
    else:
        for i in range(segs + 1):
            t = i / segs
            angle = math.radians(196.0 - t * 212.0)
            cy = y_center + math.cos(angle) * arch_r
            cz = (spring_z + arch_r * 0.20) + math.sin(angle) * arch_r * 0.96
            curve_pts.append((cy, min(top_z - 0.36, cz)))

    ext_pts = [(y_center - half_span, spring_z)] + curve_pts + [(y_center + half_span, spring_z)]
    ht = thickness_x * 0.5
    fb, ft, bb, bt = [], [], [], []
    for py, pz in ext_pts:
        fb.append(bm.verts.new((x_center - ht, py, pz)))
        ft.append(bm.verts.new((x_center - ht, py, top_z)))
        bb.append(bm.verts.new((x_center + ht, py, pz)))
        bt.append(bm.verts.new((x_center + ht, py, top_z)))
    for i in range(len(ext_pts) - 1):
        bm.faces.new((fb[i], fb[i + 1], ft[i + 1], ft[i]))
        bm.faces.new((bb[i + 1], bb[i], bt[i], bt[i + 1]))
        bm.faces.new((ft[i], ft[i + 1], bt[i + 1], bt[i]))
        bm.faces.new((bb[i], bb[i + 1], fb[i + 1], fb[i]))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()

    obj = bpy.data.objects.new(f"{name_prefix}_Arch", mesh)
    obj.data.materials.append(mat)
    bpy.context.collection.objects.link(obj)
    box_uv_project(obj, scale=0.35)
    return obj


def add_classical_column(name, x, y, height, mat, radius=0.22):
    """Slender classical Andalusian stone column with molded square base, tapered shaft & layered capital."""
    add_box(f"{name}_Plinth", (radius * 2.8, radius * 2.8, 0.30), (x, y, 0.15), mat, 0.45)
    add_cylinder(f"{name}_Torus", radius * 1.25, radius * 1.05, 0.14, 16, (x, y, 0.37), mat)
    shaft_h = max(0.5, height - 0.82)
    add_cylinder(f"{name}_Shaft", radius, radius * 0.88, shaft_h, 16, (x, y, 0.44 + shaft_h * 0.5), mat)
    add_cylinder(f"{name}_Neck", radius * 1.15, radius * 1.32, 0.18, 16, (x, y, height - 0.29), mat)
    add_box(f"{name}_Abacus", (radius * 2.9, radius * 2.9, 0.20), (x, y, height - 0.10), mat, 0.45)


def add_polyhaven_hanging_lantern(x, y, top_z, mats, drop=1.05):
    """Ornate hexagonal Andalusian pierced-brass & warm amber glass lantern with crisp cage ribs!"""
    chain_len = max(0.22, drop - 0.34)
    add_cylinder("LanternChain", 0.015, 0.015, chain_len, 6, (x, y, top_z - chain_len * 0.5), mats["wrought_iron"], smooth=False)
    crown_z = top_z - chain_len

    # Top suspension ring & fluted Moroccan brass dome cap
    add_cylinder("LanternRing", 0.045, 0.045, 0.05, 8, (x, y, crown_z - 0.02), mats["brass"])
    add_cylinder("LanternDomeTop", 0.04, 0.16, 0.14, 6, (x, y, crown_z - 0.11), mats["brass"], smooth=False)
    add_cylinder("LanternEaveTop", 0.21, 0.19, 0.04, 6, (x, y, crown_z - 0.19), mats["brass"], smooth=False)

    # Faceted hexagonal warm-amber glass chamber
    glass_h = 0.34
    glass_cz = crown_z - 0.21 - glass_h * 0.5
    add_cylinder("LanternCoreGlow", 0.125, 0.155, glass_h, 6, (x, y, glass_cz), mats["lantern_glow"], smooth=False)

    # 6 slender vertical brass corner ribs + mid filigree band so the lantern cage reads crisply against the glow!
    for k in range(6):
        ang = (k / 6.0) * math.tau + (math.pi / 6.0)
        rx = x + math.cos(ang) * 0.152
        ry = y + math.sin(ang) * 0.152
        add_cylinder(f"LanternRib_{k}", 0.013, 0.016, glass_h + 0.03, 6, (rx, ry, glass_cz), mats["wrought_iron"], smooth=False)
    add_cylinder("LanternMidBand", 0.164, 0.164, 0.026, 6, (x, y, glass_cz), mats["brass"], smooth=False)

    # Tapered hexagonal brass base & finial drop
    base_z = glass_cz - glass_h * 0.5
    add_cylinder("LanternBaseRim", 0.14, 0.17, 0.04, 6, (x, y, base_z - 0.02), mats["brass"], smooth=False)
    add_cylinder("LanternBottomCone", 0.03, 0.13, 0.11, 6, (x, y, base_z - 0.09), mats["brass"], smooth=False)
    add_cylinder("LanternFinial", 0.012, 0.032, 0.07, 8, (x, y, base_z - 0.17), mats["brass"])


def add_sculpted_fountain(x, y, z, mats):
    add_cylinder("FountainBasin", 1.38, 1.44, 0.36, 24, (x, y, z + 0.18), mats["limestone"])
    add_cylinder("FountainWaterLow", 1.26, 1.26, 0.06, 24, (x, y, z + 0.34), mats["water_fountain"])
    add_cylinder("FountainStem1", 0.24, 0.18, 0.78, 14, (x, y, z + 0.70), mats["limestone"])
    add_cylinder("FountainBowl1", 0.28, 0.84, 0.22, 22, (x, y, z + 1.12), mats["limestone"])
    add_cylinder("FountainWaterMid", 0.74, 0.74, 0.04, 22, (x, y, z + 1.22), mats["water_fountain"])
    add_cylinder("FountainStem2", 0.14, 0.10, 0.48, 12, (x, y, z + 1.46), mats["limestone"])
    add_cylinder("FountainBowl2", 0.16, 0.44, 0.16, 18, (x, y, z + 1.74), mats["limestone"])
    add_cylinder("FountainFinial", 0.08, 0.02, 0.22, 10, (x, y, z + 1.92), mats["brass"])


def export_glb(filename, has_armature=False):
    out_path = os.path.join(OUT_MODELS, filename)
    bpy.ops.export_scene.gltf(
        filepath=out_path,
        export_format="GLB",
        export_yup=True,
        export_apply=not has_armature,
        export_animations=has_armature,
        export_skins=has_armature,
        export_materials="EXPORT",
        export_image_format="JPEG",
        export_image_quality=86,
        export_texcoords=True,
        export_normals=True,
    )
    size_kb = os.path.getsize(out_path) / 1024.0
    print(f"  [EXPORTED] {filename:32s} ({size_kb:7.1f} KB)")


# ==============================================================================
# NEW HIGH-CRAFT QUATERNIUS CC0 UNIVERSAL ANIMATION LIBRARY WAYFARERS (v4)
# Distinct Andalusian Desert Wayfarer (Male) & Modest Flowing Abaya (Female)
# ==============================================================================
def build_heroic_xbot_traveler(is_female: bool, out_filename: str):
    """
    Built on Quaternius's official CC0 Universal Animation Library (`UAL_Standard.gltf`,
    53-bone Rigify humanoid at exact 1.0m scale with fluid motion-captured `Jog_Fwd_Loop`,
    `Sprint_Loop`, `Jump_Start`, `Jump_Loop`, `Jump_Land`, and `Idle_Loop` animations!).

    Brand-new refined visual style (completely distinct from the old dark triangle cape):
    - Male Traveler: Draped Ivory-Gold Keffiyeh headscarf with woven burnished-gold Agal crown,
      100% faceless shadowed interior, twin flowing silk scarf ribbons streaming gracefully behind,
      embroidered deep teal-emerald & gold waist vest/sash over warm desert ivory tunic sleeves,
      split thigh-rigged flowing coat-tails that swing naturally with every stride, espresso trousers
      & wrapped leather desert boots!
    - Female Traveler: Sculpted Modest Hijab & layered draped silk shawl with gold-trimmed trailing
      shoulder scarf, 100% faceless shadowed interior, full-length flowing pleated modest abaya
      weighted cleanly across hips/thighs/shins so it glides organically with every jog & leap!
    """
    reset_scene()
    bpy.ops.import_scene.gltf(filepath=COMM_UAL)

    armature = next(o for o in bpy.data.objects if o.type == "ARMATURE")

    # Keep ONLY our 6 silky-smooth motion-captured locomotion clips and rename cleanly
    keep_actions = {
        "Jog_Fwd_Loop": "Jog",
        "Sprint_Loop": "Sprint",
        "Jump_Start": "JumpStart",
        "Jump_Loop": "JumpAir",
        "Jump_Land": "JumpLand",
        "Idle_Loop": "Idle",
    }
    for act in list(bpy.data.actions):
        if act.name in keep_actions:
            act.name = keep_actions[act.name]
            act.use_fake_user = True
        else:
            bpy.data.actions.remove(act)

    # Clear any NLA tracks from unneeded actions so glTF exports ONLY our 6 clean animations
    if armature.animation_data:
        armature.animation_data.action = None
        for track in list(armature.animation_data.nla_tracks):
            if track.name not in keep_actions and track.name not in keep_actions.values():
                armature.animation_data.nla_tracks.remove(track)

    armature.data.pose_position = "REST"
    bpy.context.view_layer.update()

    # Fresh Desert Ivory & Emerald-Teal / Gold Silk Wayfarer palette (recolorable via RobePalette!)
    mat_cloak = make_pbr_material("TravelerCloak", base_color=(0.10, 0.34, 0.32, 1.0), roughness=0.64, double_sided=True)
    mat_tunic = make_pbr_material("TravelerTunic", base_color=(0.93, 0.89, 0.80, 1.0), roughness=0.68, double_sided=True)
    mat_scarf = make_pbr_material("TravelerScarf", base_color=(0.95, 0.91, 0.83, 1.0), roughness=0.62, double_sided=True)
    mat_trim = make_pbr_material("TravelerTrim", base_color=(0.92, 0.74, 0.32, 1.0), metallic=0.72, roughness=0.28, double_sided=True)
    mat_trousers = make_pbr_material("TravelerTrousers", base_color=(0.20, 0.16, 0.14, 1.0), roughness=0.78)
    mat_boots = make_pbr_material("TravelerBoots", base_color=(0.16, 0.10, 0.07, 1.0), roughness=0.50)
    mat_hood_void = make_pbr_material("HoodShadowVoid", base_color=(0.02, 0.03, 0.06, 1.0), roughness=0.96)

    # Dress the anatomical Quaternius CC0 Mannequin mesh in full modest flowing sleeves & pleated sirwal trousers (ZERO bare limbs!)
    body_meshes = [o for o in bpy.data.objects if o.type == "MESH"]
    for obj in body_meshes:
        mesh = obj.data
        mesh.materials.clear()
        for m in (mat_tunic, mat_trousers, mat_boots, mat_hood_void, mat_trim, mat_cloak):
            mesh.materials.append(m)

        # Tailor full billowy robe sleeves & loose Andalusian sirwal trousers for organic cloth volume
        for v in mesh.vertices:
            wco = armature.matrix_world @ v.co
            wx, wy, wz = wco.x, wco.y, wco.z
            if 0.38 <= wz <= 1.04:
                # Loose flowing sirwal trouser pleats (eliminates tight mannequin leg silhouette)
                flare = 0.026 * math.sin(((wz - 0.38) / 0.66) * math.pi)
                v.co += v.normal * (0.016 + flare)
            elif 1.04 < wz <= 1.50:
                # Flowing modest tunic/abaya sleeves all the way to the cuffs!
                arm_span = min(1.0, max(0.0, (abs(wx) - 0.16) / 0.48))
                sleeve_billow = 0.022 * math.sin(arm_span * math.pi * 0.85)
                v.co += v.normal * (0.012 + sleeve_billow)

        for poly in mesh.polygons:
            cw = armature.matrix_world @ poly.center
            wx, wy, wz = cw.x, cw.y, cw.z
            if wz > 1.54:
                # 100% faceless shadowed head inside hood/hijab
                poly.material_index = 3  # mat_hood_void
            elif wz > 1.04:
                if abs(wx) > 0.66:
                    # Soft leather/cloth desert riding gloves at hands
                    poly.material_index = 2  # mat_boots
                elif abs(wx) > 0.58:
                    # Embroidered burnished-gold wrist cuffs!
                    poly.material_index = 4  # mat_trim
                elif abs(wx) < 0.23 and not is_female:
                    # Rich outer Andalusian coat bodice on male torso
                    poly.material_index = 5  # mat_cloak
                else:
                    # Full-length flowing cream-ivory tunic sleeves (male) or modest abaya sleeves (female)
                    poly.material_index = 5 if is_female else 0
            elif wz > 0.94:
                # Burnished gold woven waist sash
                poly.material_index = 4  # mat_trim
            elif wz > 0.38:
                # Flowing warm cream-ivory sirwal trousers (male) or modest abaya under-skirt (female)
                poly.material_index = 5 if is_female else 0
            else:
                # Wrapped leather desert boots with clean calf bindings
                poly.material_index = 2
        mesh.update()
        set_smooth(obj, True)

    inv_arm = armature.matrix_world.inverted()

    def attach_garment_mesh(name, bm_world, mat, weight_fn):
        mesh = bpy.data.meshes.new(name)
        bmesh.ops.recalc_face_normals(bm_world, faces=bm_world.faces)
        for v in bm_world.verts:
            v.co = inv_arm @ v.co
        bm_world.to_mesh(mesh)
        bm_world.free()
        obj = bpy.data.objects.new(name, mesh)
        obj.data.materials.append(mat)
        bpy.context.collection.objects.link(obj)
        set_smooth(obj, True)

        vgroups = {}
        def add_w(bname, vidx, w):
            if w <= 0.001:
                return
            if bname not in vgroups:
                vgroups[bname] = obj.vertex_groups.new(name=bname)
            vgroups[bname].add([vidx], w, "ADD")

        for v in mesh.vertices:
            wpos = armature.matrix_world @ v.co
            for bname, w in weight_fn(wpos):
                add_w(bname, v.index, w)

        obj.parent = armature
        mod = obj.modifiers.new(name="Armature", type="ARMATURE")
        mod.object = armature
        return obj

    # --------------------------------------------------------------------------
    # 1. HEADWEAR: MALE DRAPED KEFFIYEH + GOLD AGAL  vs  FEMALE SCULPTED HIJAB & SHAWL
    # (UAL Mannequin faces -Y in Blender, +Z in glTF, head z ~ 1.54..1.83m)
    # --------------------------------------------------------------------------
    bm_head = bmesh.new()
    rings, segs = 16, 26
    ring_vs = []
    for r in range(rings + 1):
        t = r / rings  # 0 at lower shoulder shawl (z=1.34) -> 1 at smooth crown (z=1.86)
        cz = (1.30 if is_female else 1.38) + t * (0.56 if is_female else 0.48)
        if t < 0.34:
            ct = 1.0 - (t / 0.34)
            # Graceful shoulder-draped shawl (wider & softer for female hijab shawl, sleek keffiyeh fold for male)
            rx = 0.145 + ct * (0.165 if is_female else 0.120)
            ry_back = 0.155 + ct * (0.110 if is_female else 0.085)
            ry_front = 0.130 + ct * (0.085 if is_female else 0.055)
            y_shift = 0.015 + ct * 0.032
        else:
            ht = (t - 0.34) / 0.66
            profile = math.sin(ht * math.pi * 0.86 + 0.22)
            rx = 0.148 * profile + 0.014
            ry_back = 0.162 * profile + 0.022
            ry_front = 0.132 * profile + 0.012
            y_shift = 0.020 + 0.024 * math.sin(ht * math.pi)
        row = []
        for s in range(segs):
            a = (s / segs) * math.tau
            ca, sa = math.cos(a), math.sin(a)
            px = ca * rx
            py = y_shift + (sa * ry_back if sa >= 0 else sa * ry_front)
            fold = math.sin(a * 5.0 + t * 2.0) * 0.008 * (1.0 - t)
            row.append(bm_head.verts.new((px, py + fold, cz)))
        ring_vs.append(row)
    for r in range(rings):
        for s in range(segs):
            ns = (s + 1) % segs
            bm_head.faces.new((ring_vs[r][s], ring_vs[r][ns], ring_vs[r + 1][ns], ring_vs[r + 1][s]))
    apex = bm_head.verts.new((0.0, 0.025, 1.868))
    for s in range(segs):
        bm_head.faces.new((ring_vs[-1][s], ring_vs[-1][(s + 1) % segs], apex))

    def head_weights(wp):
        if wp.z > 1.57:
            return [("DEF-head", 1.0)]
        elif wp.z > 1.47:
            t = (wp.z - 1.47) / 0.10
            return [("DEF-head", t * 0.72), ("DEF-neck", 1.0 - t * 0.72)]
        else:
            return [("DEF-neck", 0.28), ("DEF-spine.003", 0.72)]

    # Cache lower shawl ring coordinates BEFORE attach_garment_mesh frees bm_head!
    shawl_ring0_pts = [v.co.copy() for v in ring_vs[0]]
    shawl_ring1_pts = [v.co.copy() for v in ring_vs[1]]

    # Male keffiyeh in luminous desert ivory silk; Female hijab shawl in rich matching cloak silk!
    attach_garment_mesh("WayfarerHeadscarf", bm_head, mat_cloak if is_female else mat_scarf, head_weights)

    # Woven Burnished-Gold Agal Crown Ring (Male) / Delicate Gold Shawl Border (Female)
    bm_agal = bmesh.new()
    ag_segs, tube_segs = 28, 10
    ag_R = 0.146 if not is_female else 0.140
    ag_r = 0.017 if not is_female else 0.010
    ag_z = 1.77 if not is_female else 1.36
    if is_female:
        # Gold trim ring around the lower shoulder shawl border for female!
        for s in range(segs):
            ns = (s + 1) % segs
            v0 = bm_agal.verts.new(shawl_ring0_pts[s] + Vector((0, 0.005, 0)))
            v1 = bm_agal.verts.new(shawl_ring0_pts[ns] + Vector((0, 0.005, 0)))
            v2 = bm_agal.verts.new(shawl_ring1_pts[ns] + Vector((0, 0.005, 0)))
            v3 = bm_agal.verts.new(shawl_ring1_pts[s] + Vector((0, 0.005, 0)))
            bm_agal.faces.new((v0, v1, v2, v3))
        attach_garment_mesh("ShawlGoldBorder", bm_agal, mat_trim, head_weights)
    else:
        tgrid = []
        for i in range(ag_segs):
            a = (i / ag_segs) * math.tau
            ca, sa = math.cos(a), math.sin(a)
            cx, cy = ca * ag_R, 0.022 + sa * (ag_R * 1.06)
            ring = []
            for j in range(tube_segs):
                b = (j / tube_segs) * math.tau
                cb, sb = math.cos(b), math.sin(b)
                px = cx + ca * cb * ag_r
                py = cy + sa * cb * ag_r
                pz = ag_z + sb * ag_r
                ring.append(bm_agal.verts.new((px, py, pz)))
            tgrid.append(ring)
        for i in range(ag_segs):
            ni = (i + 1) % ag_segs
            for j in range(tube_segs):
                nj = (j + 1) % tube_segs
                bm_agal.faces.new((tgrid[i][j], tgrid[ni][j], tgrid[ni][nj], tgrid[i][nj]))
        attach_garment_mesh("GoldAgalCrown", bm_agal, mat_trim, lambda wp: [("DEF-head", 1.0)])

    # --------------------------------------------------------------------------
    # 2. ICONIC BILLOWING SHOULDER CLOAK & GOLD-BORDERED CAPE (Concept Art 1:1!)
    # Wraps over both shoulders and fans out behind the traveler in lush pleated folds,
    # weighted smoothly to spine + thighs so it billows alive with every stride & leap!
    # --------------------------------------------------------------------------
    bm_cape = bmesh.new()
    bm_ctrim = bmesh.new()
    c_rows, c_cols = 16, 20
    c_top_z = 1.47 if not is_female else 1.43
    c_bot_z = 0.56 if not is_female else 0.36
    cgrid = []
    for r in range(c_rows + 1):
        t = r / c_rows
        cz = c_top_z + (c_bot_z - c_top_z) * t
        half_w = (0.23 if not is_female else 0.24) + (0.25 if not is_female else 0.27) * (t ** 0.88)
        base_back_y = 0.125 + (0.21 if not is_female else 0.18) * (t ** 1.18)
        row = []
        for c in range(c_cols + 1):
            u = (c / c_cols) * 2.0 - 1.0  # -1..+1 across shoulders/back
            # Curved wrap around shoulders at top, fanning out into pleated wing hem below
            wrap_y = -0.10 * (1.0 - t * 0.65) * (u * u)
            pleat = math.sin(u * math.pi * 3.5) * (0.022 * (t ** 0.85))
            hem_scallop = -0.028 * math.cos(u * math.pi * 1.5) * t
            px = u * half_w
            py = base_back_y + wrap_y + pleat
            pz = cz + hem_scallop
            row.append(bm_cape.verts.new((px, py, pz)))
        cgrid.append(row)

    for r in range(c_rows):
        for c in range(c_cols):
            bm_cape.faces.new((cgrid[r][c], cgrid[r][c + 1], cgrid[r + 1][c + 1], cgrid[r + 1][c]))

    # Rich burnished-gold embroidered border along bottom hem & both side edges of the cape!
    for c in range(c_cols):
        v0 = bm_ctrim.verts.new(cgrid[c_rows - 1][c].co + Vector((0, 0.004, 0)))
        v1 = bm_ctrim.verts.new(cgrid[c_rows - 1][c + 1].co + Vector((0, 0.004, 0)))
        v2 = bm_ctrim.verts.new(cgrid[c_rows][c + 1].co + Vector((0, 0.004, 0)))
        v3 = bm_ctrim.verts.new(cgrid[c_rows][c].co + Vector((0, 0.004, 0)))
        bm_ctrim.faces.new((v0, v1, v2, v3))
    for r in range(c_rows - 1):
        # Left & right vertical gold cape trim bands
        for c_idx, c_inner in ((0, 1), (c_cols, c_cols - 1)):
            p_out_a = cgrid[r][c_idx].co + Vector((0, 0.004, 0))
            p_in_a = p_out_a.lerp(cgrid[r][c_inner].co + Vector((0, 0.004, 0)), 0.42)
            p_out_b = cgrid[r + 1][c_idx].co + Vector((0, 0.004, 0))
            p_in_b = p_out_b.lerp(cgrid[r + 1][c_inner].co + Vector((0, 0.004, 0)), 0.42)
            va, vb, vc, vd = bm_ctrim.verts.new(p_out_a), bm_ctrim.verts.new(p_in_a), bm_ctrim.verts.new(p_in_b), bm_ctrim.verts.new(p_out_b)
            if c_idx == 0:
                bm_ctrim.faces.new((va, vb, vc, vd))
            else:
                bm_ctrim.faces.new((vb, va, vd, vc))

    def cape_weights(wp):
        t = max(0.0, min(1.0, (1.47 - wp.z) / 0.92))
        if t < 0.24:
            return [("DEF-spine.003", 0.85), ("DEF-neck", 0.15)]
        elif t < 0.52:
            w = (t - 0.24) / 0.28
            return [("DEF-spine.003", 1.0 - w), ("DEF-spine.002", w)]
        elif t < 0.76:
            w = (t - 0.52) / 0.24
            return [("DEF-spine.002", 1.0 - w), ("DEF-hips", w)]
        else:
            # Lower cape hem picks up subtle opposite-leg stride flutter for living cloth motion!
            w = (t - 0.76) / 0.24
            leg_pull = 0.34 * w
            if wp.x > 0.04:
                return [("DEF-hips", 1.0 - leg_pull), ("DEF-thigh.L", leg_pull)]
            elif wp.x < -0.04:
                return [("DEF-hips", 1.0 - leg_pull), ("DEF-thigh.R", leg_pull)]
            return [("DEF-hips", 1.0 - leg_pull), ("DEF-thigh.L", leg_pull * 0.5), ("DEF-thigh.R", leg_pull * 0.5)]

    attach_garment_mesh("WayfarerHeroCape", bm_cape, mat_cloak, cape_weights)
    attach_garment_mesh("CapeGoldBorder", bm_ctrim, mat_trim, cape_weights)

    # Subtle trailing silk headscarf ribbon accent floating gently over the upper cape
    bm_ribbons = bmesh.new()
    bm_rtrim = bmesh.new()
    ribbon_specs = (
        [(0.05, 0.168, 1.46, 0.92, 0.085, 0.18, 0.20)]
        if is_female else
        [(-0.05, 0.168, 1.48, 0.96, 0.075, 0.16, 0.20)]
    )
    for idx_r, (ox, oy, top_z, bot_z, half_w, drift_x, drift_y) in enumerate(ribbon_specs):
        r_rows, r_cols = 12, 5
        rgrid = []
        for r in range(r_rows + 1):
            t = r / r_rows
            cz = top_z + (bot_z - top_z) * t
            w = half_w * (0.78 + 0.35 * (1.0 - t))
            cx = ox + drift_x * (t ** 1.25) + math.sin(t * math.pi * 2.0) * 0.025 * t
            cy = oy + drift_y * (t ** 1.08) + 0.018
            row = []
            for c in range(r_cols + 1):
                u = (c / r_cols) * 2.0 - 1.0
                row.append(bm_ribbons.verts.new((cx + u * w, cy + abs(u) * 0.008, cz)))
            rgrid.append(row)
        for r in range(r_rows):
            for c in range(r_cols):
                bm_ribbons.faces.new((rgrid[r][c], rgrid[r][c + 1], rgrid[r + 1][c + 1], rgrid[r + 1][c]))
        for c in range(r_cols):
            v0 = bm_rtrim.verts.new(rgrid[r_rows - 1][c].co + Vector((0, 0.004, 0)))
            v1 = bm_rtrim.verts.new(rgrid[r_rows - 1][c + 1].co + Vector((0, 0.004, 0)))
            v2 = bm_rtrim.verts.new(rgrid[r_rows][c + 1].co + Vector((0, 0.004, 0)))
            v3 = bm_rtrim.verts.new(rgrid[r_rows][c].co + Vector((0, 0.004, 0)))
            bm_rtrim.faces.new((v0, v1, v2, v3))

    def ribbon_weights(wp):
        t = max(0.0, min(1.0, (1.48 - wp.z) / 0.56))
        if t < 0.45:
            return [("DEF-spine.003", 1.0)]
        w = (t - 0.45) / 0.55
        return [("DEF-spine.003", 1.0 - w), ("DEF-spine.002", w)]

    attach_garment_mesh("FlowingSilkRibbons", bm_ribbons, mat_scarf if not is_female else mat_tunic, ribbon_weights)
    attach_garment_mesh("RibbonGoldTips", bm_rtrim, mat_trim, ribbon_weights)

    # --------------------------------------------------------------------------
    # 3. LOWER GARMENT: MALE SPLIT FLOWING WAYFARER COAT-TAILS  vs  FEMALE FULL-LENGTH PLEATED ABAYA
    # Weighted smoothly across hips + left/right thighs (+ shins for female) for fluid running motion!
    # --------------------------------------------------------------------------
    bm_skirt = bmesh.new()
    bm_hem = bmesh.new()
    s_top = 1.02
    s_bot = 0.24 if is_female else 0.56
    s_rings, s_segs = 12, 26
    s_grid = []
    for r in range(s_rings + 1):
        t = r / s_rings
        cz = s_top + (s_bot - s_top) * t
        rx = 0.165 + (0.24 if is_female else 0.14) * (t ** 0.92)
        ry = 0.142 + (0.22 if is_female else 0.15) * (t ** 0.92)
        # Gentle trailing sweep behind the legs so thighs never poke forward through the robe!
        y_off = 0.015 + (0.065 if is_female else 0.085) * (t ** 1.1)
        row = []
        for s in range(s_segs):
            a = (s / s_segs) * math.tau
            pleat = math.sin(a * 6.0) * 0.014 * t
            row.append(bm_skirt.verts.new((math.cos(a) * (rx + pleat), y_off + math.sin(a) * (ry + pleat), cz)))
        s_grid.append(row)
    for r in range(s_rings):
        for s in range(s_segs):
            ns = (s + 1) % s_segs
            # For male: clean open front riding-vent slit so athletic legs stride freely with zero clipping!
            if not is_female:
                ang = ((s + 0.5) / s_segs) * math.tau
                if math.sin(ang) < -0.62 and r >= 3:
                    continue
            bm_skirt.faces.new((s_grid[r][s], s_grid[r][ns], s_grid[r + 1][ns], s_grid[r + 1][s]))

    # Burnished gold embroidered hem band along bottom of coat-tail / abaya
    for s in range(s_segs):
        ns = (s + 1) % s_segs
        if not is_female:
            ang = ((s + 0.5) / s_segs) * math.tau
            if math.sin(ang) < -0.62:
                continue
        v0 = bm_hem.verts.new(s_grid[s_rings - 1][s].co + Vector((0, 0.004, 0)))
        v1 = bm_hem.verts.new(s_grid[s_rings - 1][ns].co + Vector((0, 0.004, 0)))
        v2 = bm_hem.verts.new(s_grid[s_rings][ns].co + Vector((0, 0.004, 0)))
        v3 = bm_hem.verts.new(s_grid[s_rings][s].co + Vector((0, 0.004, 0)))
        bm_hem.faces.new((v0, v1, v2, v3))

    def skirt_weights(wp):
        if wp.z > 0.92:
            return [("DEF-hips", 0.72), ("DEF-spine.001", 0.28)]
        # Smooth left/right leg blending (in Blender -Y front: +X is Left, -X is Right!)
        leg_blend = max(0.0, min(1.0, (0.92 - wp.z) / 0.50))
        if wp.x > 0.02:
            if is_female and wp.z < 0.48:
                return [("DEF-thigh.L", 0.55), ("DEF-shin.L", 0.35), ("DEF-hips", 0.10)]
            return [("DEF-hips", 1.0 - 0.62 * leg_blend), ("DEF-thigh.L", 0.62 * leg_blend)]
        elif wp.x < -0.02:
            if is_female and wp.z < 0.48:
                return [("DEF-thigh.R", 0.55), ("DEF-shin.R", 0.35), ("DEF-hips", 0.10)]
            return [("DEF-hips", 1.0 - 0.62 * leg_blend), ("DEF-thigh.R", 0.62 * leg_blend)]
        return [("DEF-hips", 0.55), ("DEF-thigh.L", 0.225), ("DEF-thigh.R", 0.225)]

    attach_garment_mesh("WayfarerRobeSkirt", bm_skirt, mat_cloak, skirt_weights)
    attach_garment_mesh("RobeGoldHem", bm_hem, mat_trim, skirt_weights)

    # Orient UAL rig away from camera (-Z in glTF!) under identity TravelerRoot!
    armature.data.pose_position = "POSE"
    armature.rotation_mode = "XYZ"
    armature.rotation_euler = Euler((0.0, 0.0, math.pi), "XYZ")
    if is_female:
        armature.scale = Vector((0.93, 0.93, 0.93))

    root_empty = bpy.data.objects.new("TravelerRoot", None)
    root_empty.location = (0.0, 0.0, 0.0)
    root_empty.rotation_mode = "XYZ"
    root_empty.rotation_euler = Euler((0.0, 0.0, 0.0), "XYZ")
    root_empty.scale = (1.0, 1.0, 1.0)
    bpy.context.collection.objects.link(root_empty)
    armature.parent = root_empty

    export_glb(out_filename, has_armature=True)


# ==============================================================================
# ZONE 1: BRIGHT CREAM-LIMESTONE TWILIGHT REFLECTING POOL COURTYARD (0-25%)
# ==============================================================================
def build_zone1_courtyard_bay():
    reset_scene()
    mats = create_material_library()

    # Bright inlaid star-marble promenade
    add_box("Walkway", (3.70, BAY_LEN, 0.36), (0.0, 0.0, -0.18), mats["marble_star"], uv_scale=0.52)

    for side in (-1, 1):
        # Molded cream limestone curbs + subtle stone water-edge lotus plinths
        add_box(f"CurbIn_{side}", (0.28, BAY_LEN, 0.42), (side * 1.94, 0.0, -0.15), mats["limestone"], 0.40)
        add_box(f"CurbOut_{side}", (0.36, BAY_LEN, 0.42), (side * 4.42, 0.0, -0.15), mats["limestone"], 0.40)
        add_box(f"PoolBasin_{side}", (2.30, BAY_LEN, 0.14), (side * 3.18, 0.0, -0.42), mats["pool_basin"], 0.30)

        # Open airy cream-limestone colonnade (NO enclosed dark box roof/wall — lets moonlight cast dramatic arch shadows!)
        add_box(f"ArcadeFloor_{side}", (3.2, BAY_LEN, 0.36), (side * 6.0, 0.0, -0.18), mats["limestone_warm"], 0.35)

        for bay_y in (-3.0, 3.0):
            add_andalusian_arch_bay(
                f"Z1Arch_{side}_{int(bay_y)}",
                x_center=side * 4.55,
                y_center=bay_y,
                span_y=6.0,
                thickness_x=0.46,
                spring_z=3.35,
                top_z=5.95,
                mat=mats["limestone"],
                pointed=False,
            )
            # Projecting wrought-iron scroll bracket with warm glowing brass lantern over the reflecting pool!
            add_box(f"Z1Bracket_{side}_{int(bay_y)}", (1.05, 0.06, 0.06), (side * 4.00, bay_y, 4.95), mats["wrought_iron"], 0.5)
            add_polyhaven_hanging_lantern(side * 3.55, bay_y, 4.95, mats, drop=1.05)

            # Tall cypresses & lush garden shrubs silhouetted cleanly behind the open colonnade!
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__PineTree_1.glb"),
                target_height=5.6,
                loc_xyz=(side * 6.45, bay_y, 0.0),
                foliage_mat=mats["cypress_foliage"],
                bark_mat=mats["bark_warm"],
            )
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__Bush_1.glb"),
                target_height=0.95,
                loc_xyz=(side * 5.85, bay_y + 1.8, 0.0),
                foliage_mat=mats["olive_foliage"],
            )

        for col_y in (-6.0, 0.0):
            add_classical_column(f"Z1Col_{side}_{int(col_y)}", side * 4.55, col_y, 3.38, mats["limestone"], radius=0.22)
            # Low brass-capped stone water-side lantern plinths along the inner curb for visual richness!
            add_box(f"CurbPlinth_{side}_{int(col_y)}", (0.40, 0.40, 0.44), (side * 1.94, col_y, 0.22), mats["limestone"], 0.45)

        add_box(f"Cornice_{side}", (0.86, BAY_LEN, 0.28), (side * 4.55, 0.0, 6.08), mats["limestone"], 0.35)

    export_glb("zone1_courtyard_bay.glb")


def build_zone1_portal_arch():
    """Open, soaring freestanding Andalusian portal archway (no heavy walls blocking the reflecting pools!)."""
    reset_scene()
    mats = create_material_library()
    import_community_mesh(
        os.path.join(COMM_QENV, "modular_dungeon_1__Arch.glb"),
        scale_xyz=(1.46, 0.92, 1.54),
        loc_xyz=(0.0, 0.0, 0.0),
        override_mat=mats["limestone"],
        uv_scale=0.35,
    )
    add_box("TopFrieze", (5.8, 1.05, 0.34), (0.0, 0.0, 6.18), mats["limestone"], 0.35)
    # Suspended grand golden lantern hanging right beneath the portal keystone!
    add_polyhaven_hanging_lantern(0.0, 0.0, 5.20, mats, drop=0.85)
    export_glb("zone1_portal_arch.glb")


# ==============================================================================
# ZONE 2: OPEN WILDFLOWER, OLIVE & FOUNTAIN MEADOW (ZERO PILLARS! TERRACOTTA PATH!)
# ==============================================================================
def build_zone2_cloister_bay():
    reset_scene()
    mats = create_material_library()

    # Distinct Warm Andalusian Burnt-Terracotta Garden Runway with Cream-Stone & Moss Edging!
    add_box("TerracottaRunway", (3.55, BAY_LEN, 0.34), (0.0, 0.0, -0.17), mats["terracotta_path"], uv_scale=0.58)
    for side in (-1, 1):
        # Low natural garden kerbstone & emerald-moss trim (NO pillars, NO walls, wide-open garden horizon!)
        add_box(f"MeadowKerb_{side}", (0.28, BAY_LEN, 0.14), (side * 1.88, 0.0, 0.03), mats["limestone_warm"], uv_scale=0.45)

        # Wide rolling green meadow lawns stretching smoothly outward on both sides
        mesh = bpy.data.meshes.new(f"MeadowHill_{side}")
        bm = bmesh.new()
        nx, ny = 12, 6
        grid = []
        for ix in range(nx + 1):
            row = []
            fx = ix / nx
            px = side * (1.98 + (fx ** 1.15) * 44.0)
            for iy in range(ny + 1):
                fy = iy / ny
                py = -BAY_LEN * 0.5 + fy * BAY_LEN
                gentle_roll = math.sin(fx * math.pi * 1.8 + (0.2 if side > 0 else 0.7)) * (0.55 + fx * 1.4)
                pz = -0.06 + gentle_roll * (fx ** 0.75) + (fx ** 1.4) * 2.4
                row.append(bm.verts.new((px, py, pz)))
            grid.append(row)
        for ix in range(nx):
            for iy in range(ny):
                if side > 0:
                    bm.faces.new((grid[ix][iy], grid[ix + 1][iy], grid[ix + 1][iy + 1], grid[ix][iy + 1]))
                else:
                    bm.faces.new((grid[ix][iy + 1], grid[ix + 1][iy + 1], grid[ix + 1][iy], grid[ix][iy]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        for f in bm.faces:
            if f.normal.z < 0.0:
                f.normal_flip()
        bm.to_mesh(mesh)
        bm.free()
        hill_obj = bpy.data.objects.new(f"MeadowHill_{side}", mesh)
        hill_obj.data.materials.append(mats["garden_grass"])
        bpy.context.collection.objects.link(hill_obj)
        set_smooth(hill_obj, True)
        box_uv_project(hill_obj, scale=0.18)

        # Open garden fountain & blooming wildflowers beside the terracotta path
        add_sculpted_fountain(side * 4.55, -2.2 if side < 0 else 2.2, -0.04, mats)

        for fy in (-4.2, -0.6, 3.2):
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__Flowers.glb"),
                target_height=0.78,
                loc_xyz=(side * 2.48, fy, 0.0),
            )
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__Bush_2.glb"),
                target_height=0.82,
                loc_xyz=(side * 2.95, fy + 1.4, 0.0),
                foliage_mat=mats["olive_foliage"],
            )

        # Mediterranean Olive & Cypress trees dotting the open rolling hillside (NO colonnade walls or pillars!)
        import_community_mesh(
            os.path.join(COMM_QENV, "nature_pack__CommonTree_1.glb" if side < 0 else "nature_pack__CommonTree_2.glb"),
            target_height=4.4,
            loc_xyz=(side * 6.8, 3.2 if side < 0 else -3.0, 0.15),
            rot_xyz=(0.0, 0.0, side * 0.9),
            foliage_mat=mats["olive_foliage"],
            bark_mat=mats["bark_warm"],
        )
        import_community_mesh(
            os.path.join(COMM_QENV, "nature_pack__PineTree_2.glb"),
            target_height=5.8,
            loc_xyz=(side * 9.5, -3.8 if side < 0 else 3.6, 0.45),
            foliage_mat=mats["cypress_foliage"],
            bark_mat=mats["bark_warm"],
        )

    export_glb("zone2_cloister_bay.glb")


# ==============================================================================
# ZONE 3: VAST OPEN GOLDEN DESERT SANDS (ZERO PILLARS! ZERO WALLS! DESERT TRAIL!)
# ==============================================================================
def build_zone3_desert_bridge_bay():
    reset_scene()
    mats = create_material_library()

    # Completely Distinct Open Desert Caravan Runway:
    # Weathered ochre-sandstone flagstones & timber sleepers set directly into the desert sand (ZERO parapet walls!)
    add_box("DesertCaravanBase", (3.35, BAY_LEN, 0.24), (0.0, 0.0, -0.13), mats["desert_trail"], uv_scale=0.44)
    # Recessed cross-plank / desert flagstone joints every 2.0m for rich desert trail texture
    for step_i in range(6):
        sy = -5.0 + step_i * 2.0
        add_box(f"DesertFlagstone_{step_i}", (3.16, 1.78, 0.05), (0.0, sy, 0.005), mats["sandstone"], uv_scale=0.46)

    for side in (-1, 1):
        # Seamless 360-degree Sweeping Golden Sand Dunes starting right at the edge of the desert trail (x = +-1.48m -> +-72m!)
        # Soft windblown sand drifts gently overlap the trail edges so the trail feels nestled right in the living desert!
        mesh = bpy.data.meshes.new(f"DesertDunes_{side}")
        bm = bmesh.new()
        nx, ny = 20, 8
        grid = []
        for ix in range(nx + 1):
            row = []
            fx = ix / nx
            px = side * (1.46 + (fx ** 1.32) * 68.0)
            for iy in range(ny + 1):
                fy = iy / ny
                py = -BAY_LEN * 0.5 + fy * BAY_LEN
                # At ix == 0 (fx == 0), windblown sand drift scallops softly along the trail edge (z ~ 0.02..0.05m)
                edge_drift = (1.0 - min(1.0, fx * 6.0)) * (0.028 + 0.018 * math.sin(fy * math.tau * 2.0 + side))
                # Majestic sweeping Sahara/Arabian dune crests rising smoothly in the distance (periodic in fy so bays tile seamlessly!)
                dune_swell = (
                    math.sin(fx * math.pi * 2.6 + (0.15 if side > 0 else 0.85)) * (1.65 * (fx ** 0.72))
                    + math.cos(fy * math.tau + fx * 3.0) * 0.24 * (fx ** 0.65)
                )
                horizon_rise = (fx ** 1.45) * 7.2
                pz = -0.02 + edge_drift + dune_swell + horizon_rise
                row.append(bm.verts.new((px, py, pz)))
            grid.append(row)
        for ix in range(nx):
            for iy in range(ny):
                if side > 0:
                    bm.faces.new((grid[ix][iy], grid[ix + 1][iy], grid[ix + 1][iy + 1], grid[ix][iy + 1]))
                else:
                    bm.faces.new((grid[ix][iy + 1], grid[ix + 1][iy + 1], grid[ix + 1][iy], grid[ix][iy]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        for f in bm.faces:
            if f.normal.z < 0.0:
                f.normal_flip()
        bm.to_mesh(mesh)
        bm.free()
        dune_obj = bpy.data.objects.new(f"DesertDunes_{side}", mesh)
        dune_obj.data.materials.append(mats["desert_dune"])
        bpy.context.collection.objects.link(dune_obj)
        set_smooth(dune_obj, True)
        box_uv_project(dune_obj, scale=0.09)

        # Occasional low weathered sandstone desert way-stone / boulder far out in the dunes (NO pillars!)
        add_cylinder(
            f"DesertBoulder_{side}",
            0.65,
            0.42,
            0.45,
            7,
            (side * (8.5 if side > 0 else 11.2), 2.4 * side, 0.55),
            mats["sandstone"],
            smooth=False,
        )

    export_glb("zone3_desert_bridge_bay.glb")


def build_zone3_monumental_arch():
    reset_scene()
    mats = create_material_library()
    import_community_mesh(
        os.path.join(COMM_QENV, "modular_dungeon_1__Arch.glb"),
        scale_xyz=(1.42, 1.05, 1.62),
        loc_xyz=(0.0, 0.0, 0.0),
        override_mat=mats["sandstone"],
        uv_scale=0.30,
    )
    add_box("ArchPishtaqCap", (6.2, 1.25, 0.40), (0.0, 0.0, 6.52), mats["limestone"], 0.35)
    export_glb("zone3_monumental_arch.glb")


# ==============================================================================
# ZONE 4: OPEN SUNLIT DAWN PALM OASIS (ZERO SIDE PILLARS! EMERALD-IVORY RUNWAY!)
# ==============================================================================
def build_zone4_oasis_bay():
    reset_scene()
    mats = create_material_library()

    # Luminous Ivory Alabaster Runway inlaid with twin Emerald-Jade & Gold Ribbons!
    add_box("Walkway", (3.85, BAY_LEN, 0.36), (0.0, 0.0, -0.18), mats["marble_ivory"], uv_scale=0.48)
    for side in (-1, 1):
        add_box(f"EmeraldInlay_{side}", (0.16, BAY_LEN, 0.02), (side * 1.56, 0.0, 0.005), mats["emerald_inlay"], 0.50)
        add_box(f"GoldInlay_{side}", (0.05, BAY_LEN, 0.022), (side * 1.44, 0.0, 0.006), mats["brass"], 0.50)

        add_box(f"CurbIn_{side}", (0.24, BAY_LEN, 0.40), (side * 2.02, 0.0, -0.16), mats["limestone"], 0.42)
        add_box(f"CurbOut_{side}", (0.30, BAY_LEN, 0.40), (side * 3.92, 0.0, -0.16), mats["limestone"], 0.42)
        add_box(f"PoolBasin_{side}", (1.76, BAY_LEN, 0.14), (side * 2.97, 0.0, -0.38), mats["pool_basin"], 0.30)

        add_box(f"OasisTerrace_{side}", (3.4, BAY_LEN, 0.34), (side * 5.65, 0.0, -0.17), mats["limestone_warm"], 0.35)
        add_box(f"FlowerPlanter_{side}", (1.30, 8.6, 0.28), (side * 4.72, 0.0, 0.14), mats["limestone"], 0.40)
        add_box(f"FlowerSoil_{side}", (1.08, 8.3, 0.24), (side * 4.72, 0.0, 0.17), mats["soil"], 0.40)

        # Open golden desert dunes extending beyond the palm oasis terrace (NO enclosing colonnade pillars!)
        mesh = bpy.data.meshes.new(f"OasisHorizonDune_{side}")
        bm = bmesh.new()
        nx, ny = 10, 6
        grid = []
        for ix in range(nx + 1):
            row = []
            fx = ix / nx
            px = side * (7.2 + (fx ** 1.25) * 52.0)
            for iy in range(ny + 1):
                fy = iy / ny
                py = -BAY_LEN * 0.5 + fy * BAY_LEN
                pz = -0.12 + math.sin(fx * math.pi * 2.0 + side * 0.4) * (0.9 * fx) + (fx ** 1.4) * 4.8
                row.append(bm.verts.new((px, py, pz)))
            grid.append(row)
        for ix in range(nx):
            for iy in range(ny):
                if side > 0:
                    bm.faces.new((grid[ix][iy], grid[ix + 1][iy], grid[ix + 1][iy + 1], grid[ix][iy + 1]))
                else:
                    bm.faces.new((grid[ix][iy + 1], grid[ix + 1][iy + 1], grid[ix + 1][iy], grid[ix][iy]))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
        for f in bm.faces:
            if f.normal.z < 0.0:
                f.normal_flip()
        bm.to_mesh(mesh)
        bm.free()
        odune = bpy.data.objects.new(f"OasisHorizonDune_{side}", mesh)
        odune.data.materials.append(mats["desert_dune"])
        bpy.context.collection.objects.link(odune)
        set_smooth(odune, True)
        box_uv_project(odune, scale=0.10)

        palm_file = "nature_pack__PalmTree_1.glb" if side < 0 else "nature_pack__PalmTree_2.glb"
        import_community_mesh(
            os.path.join(COMM_QENV, palm_file),
            target_height=7.4,
            loc_xyz=(side * 5.25, -2.6 if side < 0 else 2.4, 0.0),
            rot_xyz=(0.0, 0.0, 0.9 if side < 0 else -1.2),
            foliage_mat=mats["palm_foliage"],
            bark_mat=mats["bark_warm"],
        )
        import_community_mesh(
            os.path.join(COMM_QENV, "nature_pack__PalmTree_2.glb" if side < 0 else "nature_pack__PalmTree_1.glb"),
            target_height=6.4,
            loc_xyz=(side * 6.55, 2.8 if side < 0 else -2.8, 0.0),
            rot_xyz=(0.0, 0.0, -0.6 if side < 0 else 0.7),
            foliage_mat=mats["palm_foliage"],
            bark_mat=mats["bark_warm"],
        )
        for fy in (-3.0, 0.0, 3.0):
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__Bush_1.glb"),
                target_height=0.85,
                loc_xyz=(side * 4.72, fy, 0.24),
                foliage_mat=mats["olive_foliage"],
            )
            import_community_mesh(
                os.path.join(COMM_QENV, "nature_pack__Flowers.glb"),
                target_height=0.72,
                loc_xyz=(side * 4.58, fy + 0.9, 0.24),
            )

    export_glb("zone4_oasis_bay.glb")


def build_zone4_domed_pavilion():
    reset_scene()
    mats = create_material_library()

    add_box("Plinth", (7.6, 7.6, 0.24), (0.0, 0.0, -0.12), mats["marble_ivory"], 0.35)
    offset = 2.65
    for sy in (-1, 1):
        import_community_mesh(
            os.path.join(COMM_QENV, "modular_dungeon_1__Arch.glb"),
            scale_xyz=(1.38, 0.85, 1.35),
            loc_xyz=(0.0, sy * offset, 0.0),
            override_mat=mats["limestone"],
            uv_scale=0.35,
        )
    for sx in (-1, 1):
        import_community_mesh(
            os.path.join(COMM_QENV, "modular_dungeon_1__Arch.glb"),
            scale_xyz=(1.38, 0.85, 1.35),
            loc_xyz=(sx * offset, 0.0, 0.0),
            rot_xyz=(0.0, 0.0, math.pi * 0.5),
            override_mat=mats["limestone"],
            uv_scale=0.35,
        )

    add_box("PavilionCornice", (6.5, 6.5, 0.34), (0.0, 0.0, 5.55), mats["limestone"], 0.35)
    add_cylinder("DomeDrum", 2.72, 2.68, 1.25, 24, (0.0, 0.0, 6.25), mats["limestone_warm"])
    add_cylinder("DrumRing", 2.88, 2.88, 0.22, 24, (0.0, 0.0, 6.88), mats["limestone"])

    mesh = bpy.data.meshes.new("PavilionDome")
    bm = bmesh.new()
    rings, segs = 16, 28
    ring_verts = []
    for r in range(rings + 1):
        t = r / rings
        angle = t * (math.pi * 0.5)
        rad = math.cos(angle) * 2.66 * (1.0 - 0.12 * (t ** 2.1))
        pz = 6.95 + math.sin(angle) * 2.75 + 0.30 * (t ** 3.0)
        if r == rings:
            ring_verts.append([bm.verts.new((0.0, 0.0, pz))])
        else:
            ring_verts.append([bm.verts.new((math.cos(s / segs * math.tau) * rad, math.sin(s / segs * math.tau) * rad, pz)) for s in range(segs)])
    for r in range(rings - 1):
        for s in range(segs):
            ns = (s + 1) % segs
            bm.faces.new((ring_verts[r][s], ring_verts[r][ns], ring_verts[r + 1][ns], ring_verts[r + 1][s]))
    apex = ring_verts[-1][0]
    for s in range(segs):
        bm.faces.new((ring_verts[-2][s], ring_verts[-2][(s + 1) % segs], apex))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()
    dome = bpy.data.objects.new("PavilionDome", mesh)
    dome.data.materials.append(mats["limestone"])
    bpy.context.collection.objects.link(dome)
    set_smooth(dome, True)
    box_uv_project(dome, scale=0.25)

    add_cylinder("FinialOrb", 0.16, 0.16, 0.24, 12, (0.0, 0.0, 10.1), mats["brass"])
    add_cylinder("FinialSpire", 0.05, 0.012, 0.95, 10, (0.0, 0.0, 10.45), mats["brass"])
    export_glb("zone4_domed_pavilion.glb")


def build_dhikr_medallion():
    """Sleek, jewel-like tiny 3D polished 24k golden globe (runner hits the globe; crisp hovering word card floats above via thin stem!)."""
    reset_scene()
    gold_globe_mat = make_pbr_material(
        "MedallionGoldFrame",
        base_color=(0.99, 0.80, 0.30, 1.0),
        metallic=0.90,
        roughness=0.14,
        emission_color=(1.0, 0.76, 0.24, 1.0),
        emission_strength=0.55,
    )
    gold_ring_mat = make_pbr_material(
        "GlobeEquatorialTrim",
        base_color=(1.0, 0.90, 0.58, 1.0),
        metallic=0.95,
        roughness=0.10,
        emission_color=(1.0, 0.85, 0.42, 1.0),
        emission_strength=0.75,
    )
    mesh = bpy.data.meshes.new("GoldenDhikrGlobe")
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=28, v_segments=20, radius=0.20)
    bm.to_mesh(mesh)
    bm.free()
    globe = bpy.data.objects.new("GoldenDhikrGlobe", mesh)
    globe.data.materials.append(gold_globe_mat)
    bpy.context.collection.objects.link(globe)
    set_smooth(globe, True)

    # Delicate sculpted crown & base finial caps where the thin vertical card line connects!
    add_cylinder("GlobeTopCrown", 0.045, 0.022, 0.06, 14, (0.0, 0.0, 0.20), gold_ring_mat)
    add_cylinder("GlobeBotCrown", 0.022, 0.045, 0.05, 14, (0.0, 0.0, -0.20), gold_ring_mat)
    export_glb("dhikr_medallion.glb")


def build_sanctuary_oasis_courtyard():
    """Complete 360-degree Andalusian Chahar-Bagh Paradise Courtyard surrounded by colonnades & golden dunes!"""
    reset_scene()
    mats = create_material_library()

    # 1. Wide Buildable Golden Desert Sand Plain (13m..52m) + Rolling Horizon Dunes beyond 52m..96m!
    mesh = bpy.data.meshes.new("SanctuaryHorizonDunes")
    bm = bmesh.new()
    rings, segs = 16, 48
    rgrid = []
    for r in range(rings + 1):
        fr = r / rings
        rad = 13.0 + fr * 83.0
        row = []
        for s in range(segs):
            ang = (s / segs) * math.tau
            px = math.cos(ang) * rad
            py = math.sin(ang) * rad
            if rad <= 52.0:
                # Level golden desert sand plain below Y=0 so players can build Marble & Grass tiles anywhere on the sand!
                ripple = math.sin(px * 0.25 + py * 0.18) * 0.025 + math.cos(px * 0.14 - py * 0.22) * 0.02
                pz = -0.14 + ripple
            else:
                outer_t = (rad - 52.0) / 44.0
                dune_wave = (
                    math.sin(ang * 3.0 + outer_t * 4.2) * 2.4 * outer_t
                    + math.cos(ang * 5.0 - outer_t * 3.1) * 1.5 * outer_t
                    + (outer_t ** 1.5) * 5.2
                )
                pz = -0.14 + dune_wave
            row.append(bm.verts.new((px, py, pz)))
        rgrid.append(row)
    for r in range(rings):
        for s in range(segs):
            ns = (s + 1) % segs
            bm.faces.new((rgrid[r][s], rgrid[r + 1][s], rgrid[r + 1][ns], rgrid[r][ns]))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    for f in bm.faces:
        if f.normal.z < 0.0:
            f.normal_flip()
    bm.to_mesh(mesh)
    bm.free()
    dune_obj = bpy.data.objects.new("SanctuaryHorizonDunes", mesh)
    dune_obj.data.materials.append(mats["desert_dune"])
    bpy.context.collection.objects.link(dune_obj)
    set_smooth(dune_obj, True)
    box_uv_project(dune_obj, scale=0.08)

    # 2. Four inlaid ivory-marble garden quadrants + raised central star-marble sanctuary island (leaving crisp 2.2m cross channels!)
    for qx in (-1, 1):
        for qy in (-1, 1):
            add_box(f"QuadMarble_{qx}_{qy}", (11.2, 11.2, 0.40), (qx * 6.7, qy * 6.7, -0.20), mats["marble_ivory"], uv_scale=0.36)
            # Molded limestone curbs framing the 4 reflecting water channels
            add_box(f"CurbNS_{qx}_{qy}", (0.24, 9.2, 0.44), (qx * 1.18, qy * 7.2, -0.17), mats["limestone"], 0.42)
            add_box(f"CurbEW_{qx}_{qy}", (9.2, 0.24, 0.44), (qx * 7.2, qy * 1.18, -0.17), mats["limestone"], 0.42)

    # Outer perimeter promenade & recessed dark turquoise channel basins
    add_box("PerimeterWalkN", (26.4, 2.2, 0.42), (0.0, 12.6, -0.19), mats["marble_diamond"], 0.40)
    add_box("PerimeterWalkS", (26.4, 2.2, 0.42), (0.0, -12.6, -0.19), mats["marble_diamond"], 0.40)
    add_box("PerimeterWalkE", (2.2, 23.0, 0.42), (12.6, 0.0, -0.19), mats["marble_diamond"], 0.40)
    add_box("PerimeterWalkW", (2.2, 23.0, 0.42), (-12.6, 0.0, -0.19), mats["marble_diamond"], 0.40)

    add_box("PoolBasinNS", (2.20, 23.2, 0.14), (0.0, 0.0, -0.38), mats["pool_basin"], 0.25)
    add_box("PoolBasinEW", (23.2, 2.20, 0.14), (0.0, 0.0, -0.38), mats["pool_basin"], 0.25)

    # Central octagonal inlaid star-marble platform with low limestone rim
    add_cylinder("CenterOctagonRim", 3.15, 3.22, 0.44, 8, (0.0, 0.0, -0.18), mats["limestone"], smooth=False)
    add_cylinder("CenterOctagonFloor", 2.92, 2.92, 0.46, 8, (0.0, 0.0, -0.17), mats["marble_star"], smooth=False)

    # 3. Complete 4-Sided Andalusian Colonnade Cloister Enclosure (East, West, plus South & flanking North wings!)
    for side in (-1, 1):
        for bay_y in (-9.0, -3.0, 3.0, 9.0):
            add_andalusian_arch_bay(f"SancArchEW_{side}_{int(bay_y)}", side * 12.6, bay_y, 6.0, 0.46, 3.1, 5.4, mats["limestone"], pointed=True)
        for col_y in (-12.0, -6.0, 0.0, 6.0, 12.0):
            add_classical_column(f"SancColEW_{side}_{int(col_y)}", side * 12.6, col_y, 3.12, mats["limestone"], 0.22)
        add_box(f"SancCorniceEW_{side}", (0.84, 25.6, 0.28), (side * 12.6, 0.0, 5.52), mats["limestone"], 0.35)

    # South panoramic garden balustrade with open central gateway onto the expandable desert sand!
    for bal_x in (-9.0, 9.0):
        mesh_b_before = set(bpy.data.objects)
        add_classical_baluster_section(f"SancSouthBal_{int(bal_x)}", 0.0, 0.0, 5.8, mats)
        created_b = [o for o in bpy.data.objects if o not in mesh_b_before]
        for o in created_b:
            ox, oy, oz = o.location.x, o.location.y, o.location.z
            o.rotation_euler = Euler((0.0, 0.0, math.pi * 0.5), "XYZ")
            o.location = Vector((bal_x - oy, -12.6 + ox, oz))

    for bay_x in (-9.0, 9.0):
        arch_n = add_andalusian_arch_bay(f"SancArchN_{int(bay_x)}", 0.0, 0.0, 6.0, 0.46, 3.1, 5.4, mats["limestone"], pointed=True)
        arch_n.rotation_euler = Euler((0.0, 0.0, math.pi * 0.5), "XYZ")
        arch_n.location = Vector((bay_x, 12.6, 0.0))
        add_classical_column(f"SancColN_{int(bay_x)}", bay_x - (3.0 if bay_x < 0 else -3.0), 12.6, 3.12, mats["limestone"], 0.22)
        add_classical_column(f"SancColNIn_{int(bay_x)}", -6.0 if bay_x < 0 else 6.0, 12.6, 3.12, mats["limestone"], 0.22)
        add_box(f"SancCorniceN_{int(bay_x)}", (6.6, 0.84, 0.28), (bay_x, 12.6, 5.52), mats["limestone"], 0.35)

    export_glb("sanctuary_oasis_courtyard.glb")


def build_oasis_expansion_tiles():
    """5.4m x 5.4m Expandable Oasis Ground Tiles (Marble Flooring & Lush Garden Grass) for building out onto the desert sand!"""
    # 1. Marble Flooring Tile (5.4m x 5.4m inlaid Andalusian star-marble terrace with carved limestone curbing)
    reset_scene()
    mats = create_material_library()
    add_box("MarbleTileBase", (5.42, 5.42, 0.24), (0.0, 0.0, -0.10), mats["limestone"], uv_scale=0.40)
    add_box("MarbleTileInlay", (5.08, 5.08, 0.26), (0.0, 0.0, -0.09), mats["marble_star"], uv_scale=0.38)
    for cx in (-2.54, 2.54):
        for cy in (-2.54, 2.54):
            add_box(f"MarbleCorner_{cx}_{cy}", (0.36, 0.36, 0.27), (cx, cy, -0.085), mats["limestone_warm"], uv_scale=0.5)
    export_glb("oasis_tile_marble.glb")

    # 2. Lush Garden Grass Tile (5.4m x 5.4m sunlit emerald lawn framed by warm limestone garden curbing)
    reset_scene()
    mats = create_material_library()
    lush_lawn_mat = make_pbr_material("OasisLushLawn", base_color=(0.21, 0.50, 0.24, 1.0), roughness=0.72, double_sided=True)
    gold_blossom_mat = make_pbr_material("LawnWildflowerGold", base_color=(0.95, 0.78, 0.28, 1.0), roughness=0.55)
    add_box("GrassTileCurb", (5.42, 5.42, 0.24), (0.0, 0.0, -0.10), mats["limestone"], uv_scale=0.40)
    add_box("GrassTileLawn", (5.02, 5.02, 0.27), (0.0, 0.0, -0.085), lush_lawn_mat, uv_scale=0.35)
    for idx, (fx, fy) in enumerate(((-2.1, -2.1), (2.1, 2.1), (-2.1, 2.1), (2.1, -2.1))):
        add_cylinder(f"LawnTuft_{idx}", 0.18, 0.14, 0.08, 7, (fx, fy, 0.06), lush_lawn_mat)
        add_cylinder(f"LawnBloom_{idx}", 0.07, 0.05, 0.10, 6, (fx + 0.05, fy - 0.04, 0.08), gold_blossom_mat)
    export_glb("oasis_tile_grass.glb")


def build_sanctuary_props():
    reset_scene()
    mats = create_material_library()
    import_community_mesh(os.path.join(COMM_QENV, "nature_pack__PalmTree_1.glb"), target_height=6.2, foliage_mat=mats["palm_foliage"], bark_mat=mats["bark_warm"])
    export_glb("prop_date_palm.glb")

    reset_scene()
    mats = create_material_library()
    import_community_mesh(os.path.join(COMM_QENV, "nature_pack__CommonTree_1.glb"), target_height=4.4, foliage_mat=mats["olive_foliage"], bark_mat=mats["bark_warm"])
    export_glb("prop_olive_tree.glb")

    reset_scene()
    mats = create_material_library()
    import_community_mesh(os.path.join(COMM_QENV, "nature_pack__PineTree_1.glb"), target_height=5.0, foliage_mat=mats["cypress_foliage"], bark_mat=mats["bark_warm"])
    export_glb("prop_cypress_tree.glb")

    reset_scene()
    mats = create_material_library()
    add_sculpted_fountain(0.0, 0.0, 0.0, mats)
    export_glb("prop_tiered_fountain.glb")

    reset_scene()
    mats = create_material_library()
    add_box("LanternBase", (0.56, 0.56, 0.34), (0.0, 0.0, 0.17), mats["limestone"], 0.40)
    add_cylinder("LanternPost", 0.06, 0.048, 2.85, 10, (0.0, 0.0, 1.75), mats["wrought_iron"])
    add_box("LanternArm", (0.56, 0.06, 0.06), (0.26, 0.0, 3.16), mats["wrought_iron"], 0.5)
    add_polyhaven_hanging_lantern(0.50, 0.0, 3.16, mats, drop=0.45)
    export_glb("prop_brass_lantern.glb")

    reset_scene()
    mats = create_material_library()
    add_box("BedRim", (1.4, 2.4, 0.28), (0.0, 0.0, 0.14), mats["limestone"], 0.40)
    add_box("BedSoil", (1.15, 2.15, 0.24), (0.0, 0.0, 0.17), mats["soil"], 0.40)
    for fy in (-0.65, 0.0, 0.65):
        import_community_mesh(os.path.join(COMM_QENV, "nature_pack__Bush_1.glb"), target_height=0.80, loc_xyz=(0.0, fy, 0.24), foliage_mat=mats["olive_foliage"])
        import_community_mesh(os.path.join(COMM_QENV, "nature_pack__Flowers.glb"), target_height=0.72, loc_xyz=(0.25 if fy == 0 else -0.22, fy, 0.24))
    export_glb("prop_flower_bed.glb")


def build_five_tasbih_beads():
    bead_specs = [
        ("tasbih_bead_jade.glb", "BeadJade", (0.07, 0.27, 0.20, 1.0), 0.05, 0.16, None),
        ("tasbih_bead_olive_wood.glb", "BeadOliveWood", (0.48, 0.31, 0.17, 1.0), 0.0, 0.42, "wood"),
        ("tasbih_bead_obsidian.glb", "BeadObsidian", (0.07, 0.08, 0.10, 1.0), 0.12, 0.48, None),
        ("tasbih_bead_pearl.glb", "BeadPearl", (0.93, 0.89, 0.82, 1.0), 0.06, 0.14, None),
        ("tasbih_bead_amber.glb", "BeadAmber", (0.86, 0.49, 0.09, 1.0), 0.0, 0.15, None),
    ]
    for fname, mname, col, met, rough, tex_key in bead_specs:
        reset_scene()
        mats = create_material_library()
        bead_mat = mats["wood"] if tex_key == "wood" else make_pbr_material(mname, base_color=col, metallic=met, roughness=rough)
        mesh = bpy.data.meshes.new(mname)
        bm = bmesh.new()
        bmesh.ops.create_uvsphere(bm, u_segments=24, v_segments=16, radius=0.48)
        bm.to_mesh(mesh)
        bm.free()
        obj = bpy.data.objects.new(mname, mesh)
        obj.data.materials.append(bead_mat)
        bpy.context.collection.objects.link(obj)
        set_smooth(obj, True)
        add_cylinder("BrassCapTop", 0.22, 0.14, 0.12, 16, (0.0, 0.0, 0.48), mats["brass"])
        add_cylinder("BrassCapBot", 0.14, 0.22, 0.12, 16, (0.0, 0.0, -0.48), mats["brass"])
        export_glb(fname)


def validate_and_write_manifest():
    manifest = {}
    for fname in sorted(os.listdir(OUT_MODELS)):
        if not fname.endswith(".glb"):
            continue
        path = os.path.join(OUT_MODELS, fname)
        with open(path, "rb") as f:
            magic, version, length = struct.unpack("<4sII", f.read(12))
            assert magic == b"glTF", f"Invalid GLB header in {fname}"
            chunk_len, chunk_type = struct.unpack("<I4s", f.read(8))
            assert chunk_type == b"JSON"
            gltf_json = json.loads(f.read(chunk_len).decode("utf-8"))
        manifest[fname] = {
            "bytes": os.path.getsize(path),
            "meshes": len(gltf_json.get("meshes", [])),
            "skins": len(gltf_json.get("skins", [])),
            "materials": [m.get("name", "") for m in gltf_json.get("materials", [])],
            "animations": [a.get("name", "") for a in gltf_json.get("animations", [])],
        }
    mpath = os.path.join(OUT_MODELS, "asset_manifest.json")
    with open(mpath, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)
    print(f"Validated {len(manifest)} art-directed GLB assets -> {mpath}")


def main():
    import sys
    travelers_only = "--travelers-only" in sys.argv
    oasis_only = "--oasis-only" in sys.argv
    print("=== Building Art-Directed Quaternius UAL Wayfarers & Andalusian World (v5) ===")
    if oasis_only:
        build_sanctuary_oasis_courtyard()
        build_oasis_expansion_tiles()
        validate_and_write_manifest()
        print("=== Oasis Assets Done ===")
        return
    build_heroic_xbot_traveler(is_female=False, out_filename="traveler_male.glb")
    build_heroic_xbot_traveler(is_female=True, out_filename="traveler_female.glb")
    if not travelers_only:
        build_zone1_courtyard_bay()
        build_zone1_portal_arch()
        build_zone2_cloister_bay()
        build_zone3_desert_bridge_bay()
        build_zone3_monumental_arch()
        build_zone4_oasis_bay()
        build_zone4_domed_pavilion()
        build_dhikr_medallion()
        build_sanctuary_oasis_courtyard()
        build_oasis_expansion_tiles()
        build_sanctuary_props()
        build_five_tasbih_beads()
    validate_and_write_manifest()
    print("=== Done ===")


if __name__ == "__main__":
    main()
