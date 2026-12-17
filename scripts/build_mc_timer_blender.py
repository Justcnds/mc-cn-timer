import os
import math
import struct
import zlib
import bpy
import bmesh
from mathutils import Vector, Matrix

PROJECT_DIR = r"E:\cursorProject\mc-cn-timer"
OUT_DIR = os.path.join(PROJECT_DIR, "src", "hot", "resources", "cntimer_models")
BLEND_OUT = os.path.join(PROJECT_DIR, "blender", "desktop_timer_mc.blend")
os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(os.path.dirname(BLEND_OUT), exist_ok=True)

# 4x4 grid of 32x32 pixel-art tiles in a 128x128 RGBA atlas (crisp GL_NEAREST MC pixels!)
TILE_SIZE = 32
ATLAS_SIZE = 128
TILES = {
    'body':      (0, 0),  # Matte dark graphite chassis
    'bezel':     (1, 0),  # Brushed gunmetal display bezel
    'screen':    (2, 0),  # Deep obsidian LED glass backing
    'base':      (3, 0),  # Weighted anodized aluminum stand
    'rubber':    (0, 1),  # Dark charcoal rubber feet / grip
    'btn_start': (1, 1),  # Emerald green Start/Pause plunger button
    'btn_reset': (2, 1),  # Crimson red Reset plunger button
    'brass':     (3, 1),  # Brushed champagne-gold / brass accent bar
    'chrome':    (0, 2),  # Brushed silver metal collars & screws
    'strut':     (1, 2),  # Rear kickstand dark steel
}


def write_png(path, w, h, rgba_bytes):
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(rgba_bytes[y * stride:(y + 1) * stride])
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def clamp_u8(v):
    return max(0, min(255, int(round(v))))


def build_pixel_atlas(filepath):
    buf = bytearray(ATLAS_SIZE * ATLAS_SIZE * 4)

    def put(x, y, r, g, b, a=255):
        if 0 <= x < ATLAS_SIZE and 0 <= y < ATLAS_SIZE:
            idx = (y * ATLAS_SIZE + x) * 4
            buf[idx] = clamp_u8(r)
            buf[idx + 1] = clamp_u8(g)
            buf[idx + 2] = clamp_u8(b)
            buf[idx + 3] = clamp_u8(a)

    def hash_n(x, y, seed):
        n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
        n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
        return ((n ^ (n >> 16)) & 0xFF) / 255.0 - 0.5

    pal = {
        'body':      (46, 51, 60),
        'bezel':     (72, 79, 92),
        'screen':    (11, 14, 19),
        'base':      (34, 38, 46),
        'rubber':    (22, 24, 29),
        'btn_start': (54, 186, 118),
        'btn_reset': (214, 66, 58),
        'brass':     (216, 174, 92),
        'chrome':    (186, 194, 206),
        'strut':     (58, 64, 74),
    }

    for name, (tx, ty) in TILES.items():
        br, bg, bb = pal[name]
        x0, y0 = tx * TILE_SIZE, ty * TILE_SIZE
        seed = tx * 31 + ty * 97 + 7
        for py in range(TILE_SIZE):
            for px in range(TILE_SIZE):
                # Subtle MC 16x16-feel pixel grain (2x2 texel blocks)
                gx, gy = px // 2, py // 2
                n = hash_n(gx, gy, seed)
                delta = n * (14.0 if name in ('body', 'base', 'strut') else 9.0)
                if name == 'screen':
                    # Subtle diagonal glass sheen & recessed dark inner edge
                    edge = min(px, py, TILE_SIZE - 1 - px, TILE_SIZE - 1 - py)
                    sheen = 10.0 if (px + py) in (18, 19, 20, 26, 27) else 0.0
                    delta = (-4.0 if edge < 2 else 0.0) + sheen + n * 3.0
                elif name in ('bezel', 'chrome', 'brass'):
                    # Brushed horizontal metallic sheen
                    delta = hash_n(0, gy, seed) * 14.0 + (6.0 if py < 3 else (-6.0 if py > TILE_SIZE - 4 else 0.0))
                elif name in ('btn_start', 'btn_reset'):
                    edge = min(px, py, TILE_SIZE - 1 - px, TILE_SIZE - 1 - py)
                    delta = (18.0 if edge < 3 else 0.0) + n * 8.0
                put(x0 + px, y0 + py, br + delta, bg + delta, bb + delta, 255)

    write_png(filepath, ATLAS_SIZE, ATLAS_SIZE, bytes(buf))
    print(f"[Blender-Timer] Saved 128x128 pixel-art atlas: {filepath}")


def tile_uv_rect(tile_name):
    tx, ty = TILES[tile_name]
    pad = 1.5 / ATLAS_SIZE
    u0 = tx * TILE_SIZE / ATLAS_SIZE + pad
    u1 = (tx + 1) * TILE_SIZE / ATLAS_SIZE - pad
    # Flip V for OpenGL/Blender bottom-up UV
    v1 = 1.0 - (ty * TILE_SIZE / ATLAS_SIZE + pad)
    v0 = 1.0 - ((ty + 1) * TILE_SIZE / ATLAS_SIZE - pad)
    return u0, v0, u1, v1


def set_face_uv_rect(bm, uv_layer, tile_name):
    u0, v0, u1, v1 = tile_uv_rect(tile_name)
    for f in bm.faces:
        loops = list(f.loops)
        n = len(loops)
        if n == 4:
            coords = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            for i, lp in enumerate(loops):
                lp[uv_layer].uv = coords[i]
        else:
            for i, lp in enumerate(loops):
                ang = 2.0 * math.pi * i / max(1, n)
                lp[uv_layer].uv = ((u0 + u1) * 0.5 + (u1 - u0) * 0.45 * math.cos(ang),
                                   (v0 + v1) * 0.5 + (v1 - v0) * 0.45 * math.sin(ang))


def add_mc_box(name, size, loc=(0, 0, 0), rot=(0, 0, 0), tile='body', chamfer=0.0, col=None, parent_mat=None):
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    sx, sy, sz = size
    for v in bm.verts:
        v.co.x *= sx
        v.co.y *= sy
        v.co.z *= sz
    if chamfer > 0.0:
        bmesh.ops.bevel(bm, geom=list(bm.edges), offset=chamfer, segments=1, affect='EDGES', clamp_overlap=True)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    uv_layer = bm.loops.layers.uv.new("UVMap")
    set_face_uv_rect(bm, uv_layer, tile)

    # Apply local rotation & translation, then optional parent matrix
    mat_loc = Matrix.Translation(Vector(loc))
    mat_rot = Matrix.Rotation(rot[2], 4, 'Z') @ Matrix.Rotation(rot[1], 4, 'Y') @ Matrix.Rotation(rot[0], 4, 'X')
    xf = mat_loc @ mat_rot
    if parent_mat is not None:
        xf = parent_mat @ xf
    bmesh.ops.transform(bm, matrix=xf, verts=bm.verts)

    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    (col or bpy.context.scene.collection).objects.link(obj)
    return obj


def export_mc_obj(obj, filepath):
    """Exports triangulated/quad OBJ converted from Blender Z-up (+Y forward) to MC Y-up (+Z forward)."""
    mesh = obj.data
    verts = mesh.vertices
    uv_layer = mesh.uv_layers.active.data
    lines = ["# MC-Style 60-deg Desktop Timer OBJ (Blender -> Minecraft Y-up +Z-front)\n"]
    # Convert Blender (x, y, z) -> Minecraft (x, z, y) with handedness preserved:
    # Actually Blender (x, y, z) -> MC (-x, z, y) is a pure +90° rotation around X? Wait:
    # Let's match build_mc_style_camera_blender.py EXACTLY:
    # In build_mc_style_camera_blender.py: (vx, vz, vy) or (-vx, vz, vy)? Let's use pure right-handed (vx, vz, -vy) or (vx, vz, vy)
    # Specifically: Blender +Z (up) -> MC +Y (up); Blender +Y (front) -> MC +Z (front); Blender +X (right) -> MC -X (left) keeps right-handed!
    for v in verts:
        mc_x = -v.co.x
        mc_y = v.co.z
        mc_z = v.co.y
        lines.append(f"v {mc_x:.5f} {mc_y:.5f} {mc_z:.5f}\n")

    vt_idx = 1
    vn_idx = 1
    face_lines = []
    for poly in mesh.polygons:
        nx = -poly.normal.x
        ny = poly.normal.z
        nz = poly.normal.y
        lines.append(f"vn {nx:.5f} {ny:.5f} {nz:.5f}\n")
        cur_vn = vn_idx
        vn_idx += 1
        f_toks = []
        for li in poly.loop_indices:
            uv = uv_layer[li].uv
            lines.append(f"vt {uv.x:.5f} {1.0 - uv.y:.5f}\n")
            vi = mesh.loops[li].vertex_index + 1
            f_toks.append(f"{vi}/{vt_idx}/{cur_vn}")
            vt_idx += 1
        face_lines.append("f " + " ".join(f_toks) + "\n")

    lines.extend(face_lines)
    with open(filepath, "w", encoding="utf-8") as f:
        f.writelines(lines)
    print(f"[Blender-Timer] Exported OBJ: {filepath} ({len(mesh.polygons)} polys)")


def build_mc_timer():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    col = bpy.data.collections.new("DesktopTimer")
    bpy.context.scene.collection.children.link(col)

    # =========================================================================
    # 1. WEIGHTED FLAT DESK BASE (Z = 0.0 .. 0.065 in Blender = Y = 0.0 .. 0.065 in MC)
    # =========================================================================
    # 4 rubber feet at corners
    for fx in (-0.30, 0.30):
        for fy in (-0.18, 0.16):
            add_mc_box(f"Foot_{fx}_{fy}", (0.10, 0.08, 0.016), loc=(fx, fy, 0.008), tile='rubber', col=col)
    # Weighted anodized aluminum desk plinth
    add_mc_box("BasePlinth", (0.74, 0.44, 0.046), loc=(0.0, -0.01, 0.039), tile='base', chamfer=0.008, col=col)
    # Signature brushed brass front accent strip on the desk plinth
    add_mc_box("BaseBrassTrim", (0.64, 0.020, 0.014), loc=(0.0, 0.208, 0.038), tile='brass', col=col)
    # Rear kickstand wedge supporting the 60° tilted housing
    add_mc_box("KickstandL", (0.065, 0.22, 0.22), loc=(-0.22, -0.10, 0.15), rot=(-math.radians(24.0), 0, 0), tile='strut', chamfer=0.005, col=col)
    add_mc_box("KickstandR", (0.065, 0.22, 0.22), loc=( 0.22, -0.10, 0.15), rot=(-math.radians(24.0), 0, 0), tile='strut', chamfer=0.005, col=col)
    add_mc_box("KickstandBridge", (0.48, 0.06, 0.08), loc=(0.0, -0.12, 0.14), tile='base', chamfer=0.004, col=col)

    # =========================================================================
    # 2. 60° UPWARD-TILTED STOPWATCH HOUSING (30° tilt back from vertical -> face normal points 60° upward!)
    # Wait: let's verify angle!
    # Vertical screen = 90° from floor (face normal horizontal, 0° upward).
    # Flat horizontal = 0° from floor (face normal straight up, 90° upward).
    # "朝上60°的，不是直直的90°，大概60°左右":
    # Screen surface sits at a 60° elevation angle from the horizontal desk (tilted 30° back from vertical)!
    # In Blender (X=right, Y=front, Z=up): rotating around +X by +30° tilts local +Z backward (-Y) and tilts
    # local +Y (front face) UPWARD by 30° -> the panel sits cleanly at 60° to the table!
    # =========================================================================
    tilt_rad = math.radians(30.0)  # Panel stands at 60° to the desk (30° leaned back from vertical 90°)
    pivot = Vector((0.0, 0.03, 0.24))
    head_mat = Matrix.Translation(pivot) @ Matrix.Rotation(tilt_rad, 4, 'X')

    # Main blocky-chamfered timer housing (local: X=width 0.78, Y=depth 0.14, Z=height 0.36)
    add_mc_box("TimerChassis", (0.78, 0.14, 0.36), loc=(0.0, 0.0, 0.0), tile='body', chamfer=0.014, col=col, parent_mat=head_mat)
    # Brushed gunmetal front bezel framing the recessed digital glass
    add_mc_box("BezelTop",    (0.74, 0.034, 0.036), loc=(0.0, 0.066,  0.148), tile='bezel', chamfer=0.004, col=col, parent_mat=head_mat)
    add_mc_box("BezelBottom", (0.74, 0.034, 0.036), loc=(0.0, 0.066, -0.148), tile='bezel', chamfer=0.004, col=col, parent_mat=head_mat)
    add_mc_box("BezelLeft",   (0.042, 0.034, 0.270), loc=(-0.349, 0.066, 0.0), tile='bezel', chamfer=0.004, col=col, parent_mat=head_mat)
    add_mc_box("BezelRight",  (0.042, 0.034, 0.270), loc=( 0.349, 0.066, 0.0), tile='bezel', chamfer=0.004, col=col, parent_mat=head_mat)

    # Recessed Deep Obsidian Digital LED Glass Face (front surface at local Y = +0.072)
    add_mc_box("LedScreen", (0.66, 0.014, 0.260), loc=(0.0, 0.065, 0.0), tile='screen', col=col, parent_mat=head_mat)

    # 4 tiny chrome corner screws on front bezel
    for sx in (-0.348, 0.348):
        for sz in (-0.148, 0.148):
            add_mc_box(f"Screw_{sx}_{sz}", (0.016, 0.010, 0.016), loc=(sx, 0.082, sz), tile='chrome', col=col, parent_mat=head_mat)

    # Top-mounted tactile mechanical plunger buttons (Right = Start/Pause Green, Left = Reset Red)
    add_mc_box("StartCollar", (0.140, 0.070, 0.020), loc=( 0.17, 0.0, 0.188), tile='chrome', chamfer=0.003, col=col, parent_mat=head_mat)
    add_mc_box("StartButton", (0.118, 0.056, 0.032), loc=( 0.17, 0.0, 0.210), tile='btn_start', chamfer=0.005, col=col, parent_mat=head_mat)
    add_mc_box("ResetCollar", (0.110, 0.066, 0.020), loc=(-0.19, 0.0, 0.188), tile='chrome', chamfer=0.003, col=col, parent_mat=head_mat)
    add_mc_box("ResetButton", (0.088, 0.052, 0.028), loc=(-0.19, 0.0, 0.208), tile='btn_reset', chamfer=0.005, col=col, parent_mat=head_mat)

    # Top brass brand badge between the buttons
    add_mc_box("TopBadge", (0.12, 0.022, 0.012), loc=(-0.01, 0.01, 0.184), tile='brass', col=col, parent_mat=head_mat)

    # Join all pieces into a single clean OBJ mesh
    objs = list(col.objects)
    bpy.ops.object.select_all(action='DESELECT')
    for o in objs:
        o.select_set(True)
    bpy.context.view_layer.objects.active = objs[0]
    bpy.ops.object.join()
    joined = bpy.context.active_object
    joined.name = "DesktopTimer"
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)

    atlas_path = os.path.join(OUT_DIR, "timer_atlas.png")
    build_pixel_atlas(atlas_path)
    bpy.ops.wm.save_as_mainfile(filepath=BLEND_OUT)
    export_mc_obj(joined, os.path.join(OUT_DIR, "timer_mc.obj"))
    print("[Blender-Timer] ALL DONE!")


if __name__ == "__main__":
    build_mc_timer()
