"""A small reader for plain (uncompressed) GLB files: gives the triangles with each triangle's material name and colour."""
import json, struct
import numpy as np

_COMP = {5120: np.int8, 5121: np.uint8, 5122: np.int16, 5123: np.uint16, 5125: np.uint32, 5126: np.float32}
_N = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}


def read_glb(path):
    b = open(path, "rb").read()
    off = 12; js = None; binc = b""
    while off < len(b):
        clen, ctype = struct.unpack("<II", b[off:off + 8]); chunk = b[off + 8:off + 8 + clen]; off += 8 + clen
        if ctype == 0x4E4F534A: js = json.loads(chunk)
        elif ctype == 0x004E4942: binc = chunk
    return js, binc


def _accessor(js, binc, i):
    a = js["accessors"][i]; bv = js["bufferViews"][a["bufferView"]]
    dt = np.dtype(_COMP[a["componentType"]]); n = _N[a["type"]]
    start = bv.get("byteOffset", 0) + a.get("byteOffset", 0); stride = bv.get("byteStride", 0)
    if stride and stride != dt.itemsize * n:
        raw = np.frombuffer(binc, np.uint8, a["count"] * stride, start).reshape(a["count"], stride)
        arr = np.ascontiguousarray(raw[:, :dt.itemsize * n]).view(dt).reshape(a["count"], n)
    else:
        arr = np.frombuffer(binc, dt, a["count"] * n, start).reshape(a["count"], n)
    if a.get("normalized"): arr = arr.astype(np.float32) / np.iinfo(dt).max
    return arr


def _local(node):
    if "matrix" in node: return np.array(node["matrix"], dtype=np.float64).reshape(4, 4).T
    t = node.get("translation", [0, 0, 0]); q = node.get("rotation", [0, 0, 0, 1]); s = node.get("scale", [1, 1, 1])
    x, y, z, w = q
    R = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                  [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                  [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])
    M = np.eye(4); M[:3, :3] = R * np.array(s); M[:3, 3] = t
    return M


def triangles(path):
    """Returns (tris, names, colours): tris (n,3,3) float32 in glTF axes (x east, y up, z south), the material name and linear RGB colour of each triangle."""
    js, binc = read_glb(path)
    nodes = js.get("nodes", []); mats = js.get("materials", [])
    out = []
    def walk(i, parent):
        node = nodes[i]; M = parent @ _local(node)
        if "mesh" in node:
            for p in js["meshes"][node["mesh"]]["primitives"]:
                if p.get("mode", 4) != 4 or "POSITION" not in p["attributes"]: continue
                pos = _accessor(js, binc, p["attributes"]["POSITION"]).astype(np.float64)
                pos = pos @ M[:3, :3].T + M[:3, 3]
                idx = _accessor(js, binc, p["indices"]).reshape(-1) if "indices" in p else np.arange(len(pos))
                idx = idx[:len(idx) // 3 * 3].reshape(-1, 3)
                m = mats[p["material"]] if "material" in p else {}
                col = m.get("pbrMetallicRoughness", {}).get("baseColorFactor", [0.8, 0.8, 0.8, 1])[:3]
                out.append((pos[idx].astype(np.float32), m.get("name", ""), col))
        for c in node.get("children", []): walk(c, M)
    scenes = js.get("scenes", [{"nodes": list(range(len(nodes)))}])
    for r in scenes[js.get("scene", 0)].get("nodes", []): walk(r, np.eye(4))
    if not out: return np.zeros((0, 3, 3), np.float32), [], np.zeros((0, 3))
    T = np.concatenate([o[0] for o in out]); names = []; cols = []
    for tri, nm, col in out:
        names += [nm] * len(tri); cols.append(np.tile(np.array(col, dtype=np.float64), (len(tri), 1)))
    return T, names, np.concatenate(cols)
