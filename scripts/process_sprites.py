#!/usr/bin/env python3
"""
Alpha-cut, interior cutout, 2px magenta despill, tight-crop/resize, and dark
checkerboard contact-sheet generator for Galaxy Swarm sprites and backdrops.
"""

from __future__ import annotations

import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/c44d1d8a-33b7-478f-8003-98a00cb7cdce"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sprites")
CONTACT_PATH = os.path.join(ART_DIR, "scratch", "sprite_contact_sheet.png")

BACKDROPS = [
    "bg_nebula",
    "bg_asteroids",
    "bg_supernova",
    "bg_void_citadel",
]

# name -> (dimension_mode, target_px) where dimension_mode is 'h' or 'w'
SPRITES: dict[str, tuple[str, int]] = {
    "ship_player_1": ("h", 64),
    "ship_player_2": ("h", 64),
    "ship_captured": ("h", 56),
    "shield_hex": ("h", 84),
    "enemy_drone_1": ("h", 44),
    "enemy_drone_2": ("h", 44),
    "enemy_escort_1": ("h", 48),
    "enemy_escort_2": ("h", 48),
    "enemy_commander_full_1": ("h", 56),
    "enemy_commander_full_2": ("h", 56),
    "enemy_commander_dmg_1": ("h", 56),
    "enemy_commander_dmg_2": ("h", 56),
    "enemy_dragonfly_1": ("h", 46),
    "enemy_dragonfly_2": ("h", 46),
    "enemy_scorpion_1": ("h", 46),
    "enemy_scorpion_2": ("h", 46),
    "boss_dreadnought": ("w", 192),
    "boss_hive_queen": ("w", 192),
    "boss_leviathan": ("w", 192),
    "boss_overmind": ("w", 192),
    "meteor_small": ("h", 40),
    "meteor_large": ("h", 64),
    "crate_treasure": ("h", 48),
    "drop_credit": ("h", 36),
    "drop_letter_capsule": ("h", 36),
    "drop_shield": ("h", 36),
    "drop_x2": ("h", 36),
    "drop_rapid": ("h", 36),
    "drop_magnet": ("h", 36),
    "drop_warp": ("h", 36),
    "drop_skull": ("h", 36),
    "shot_laser": ("h", 26),
    "shot_plasma": ("h", 28),
    "shot_enemy": ("h", 22),
    "fx_explosion_1": ("h", 56),
    "fx_explosion_2": ("h", 68),
    "fx_explosion_3": ("h", 72),
}


def find_latest(name: str) -> str:
    matches = glob.glob(os.path.join(ART_DIR, f"{name}_*.jpg"))
    if not matches:
        matches = glob.glob(os.path.join(ART_DIR, f"{name}.jpg"))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    matches.sort(key=os.path.getmtime)
    return matches[-1]


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((576, 1024), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.68)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.30 * (nx * nx * 0.55 + ny * ny * 0.45), 0.55, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, mode: str, target_px: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    # 1. Seed perimeter pixels and run 4-neighbor BFS flood-fill
    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    # 2. Interior pure-magenta pass for enclosed pockets
    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 3. 2-pixel edge despill to remove pink JPEG anti-aliasing halos
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    # 4. Tight-crop with 2px pad and resize to target size
    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if mode == "h" and out.height > 0:
        nw = max(1, int(round(out.width * (target_px / float(out.height)))))
        out = out.resize((nw, target_px), Image.Resampling.LANCZOS)
    elif mode == "w" and out.width > 0:
        nh = max(1, int(round(out.height * (target_px / float(out.width)))))
        out = out.resize((target_px, nh), Image.Resampling.LANCZOS)

    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_contact_sheet(backdrops: list[tuple[str, Image.Image]], sprites: list[tuple[str, Image.Image]]) -> None:
    os.makedirs(os.path.dirname(CONTACT_PATH), exist_ok=True)
    cols = 6
    cell_w, cell_h = 200, 175
    rows_bg = 1
    rows_sp = math.ceil(len(sprites) / cols)
    total_w = cols * cell_w
    total_h = (rows_bg + rows_sp) * cell_h + 20

    sheet = Image.new("RGB", (total_w, total_h), (28, 20, 18))
    draw = ImageDraw.Draw(sheet)

    # Dark checkerboard across sprite area
    sq = 12
    for cy in range(rows_bg * cell_h, total_h, sq):
        for cx in range(0, total_w, sq):
            if ((cx // sq) + (cy // sq)) % 2 == 1:
                draw.rectangle((cx, cy, cx + sq - 1, cy + sq - 1), fill=(44, 32, 28))

    # Row 0: Backdrops
    for idx, (name, bg) in enumerate(backdrops):
        x0 = idx * cell_w + 10
        y0 = 10
        thumb = bg.copy()
        thumb.thumbnail((cell_w - 20, cell_h - 34), Image.Resampling.LANCZOS)
        sheet.paste(thumb, (x0 + (cell_w - 20 - thumb.width) // 2, y0))
        draw.text((x0 + 4, y0 + cell_h - 26), name, fill=(248, 250, 252))

    # Sprites grid
    for idx, (name, sp) in enumerate(sprites):
        r = rows_bg + idx // cols
        c = idx % cols
        x0 = c * cell_w
        y0 = r * cell_h + 10
        thumb = sp.copy()
        thumb.thumbnail((cell_w - 24, cell_h - 36), Image.Resampling.LANCZOS)
        px = x0 + (cell_w - thumb.width) // 2
        py = y0 + (cell_h - 28 - thumb.height) // 2
        sheet.paste(thumb, (px, py), thumb)
        draw.text((x0 + 8, y0 + cell_h - 24), f"{name} ({sp.width}x{sp.height})", fill=(248, 250, 252))

    sheet.save(CONTACT_PATH, optimize=True)
    print(f"Contact sheet written: {CONTACT_PATH}")


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    processed_bgs: list[tuple[str, Image.Image]] = []
    for name in BACKDROPS:
        processed_bgs.append((name, process_backdrop(name)))
        print(f"Processed backdrop: {name}.png")

    processed_sprites: list[tuple[str, Image.Image]] = []
    for name, (mode, target_px) in SPRITES.items():
        processed_sprites.append((name, process_sprite(name, mode, target_px)))
        print(f"Processed sprite: {name}.png")

    build_contact_sheet(processed_bgs, processed_sprites)


if __name__ == "__main__":
    main()
