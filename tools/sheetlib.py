"""Shared helpers for turning approved progression sheets into stage sprites."""
import numpy as np
from PIL import Image
from scipy import ndimage

STAGES = ["clean", "taken", "bound", "converged"]


def load_rgb(path):
    return np.asarray(Image.open(path).convert("RGB")).astype(np.float32)


def background_model(img):
    """Smooth estimate of the sheet's (vignetted, dark) background."""
    h, w, _ = img.shape
    lum = img.mean(2)
    # background is the darkest broad field; take a low percentile per coarse tile
    ty, tx = 8, 16
    grid = np.zeros((ty, tx, 3), np.float32)
    for i in range(ty):
        for j in range(tx):
            t = img[i * h // ty:(i + 1) * h // ty, j * w // tx:(j + 1) * w // tx].reshape(-1, 3)
            tl = t.mean(1)
            sel = t[tl <= np.percentile(tl, 30)]
            grid[i, j] = np.median(sel, 0)
    bg = np.stack([np.asarray(Image.fromarray(grid[..., c]).resize((w, h), Image.BICUBIC)) for c in range(3)], 2)
    return bg


def foreground(img, bg=None, thresh=26):
    if bg is None:
        bg = background_model(img)
    d = np.abs(img - bg).sum(2)
    fg = d > thresh
    fg = ndimage.binary_closing(fg, iterations=2)
    fg = ndimage.binary_fill_holes(fg) & (d > thresh * 0.6) | fg
    return fg


def find_cells(img, n=4):
    """Bounding boxes (x0, y0, x1, y1) of the n ships, left to right."""
    h, w, _ = img.shape
    fg = foreground(img)
    lab, k = ndimage.label(fg)
    if k == 0:
        raise ValueError("no foreground")
    sizes = ndimage.sum(fg, lab, range(1, k + 1))
    big = np.isin(lab, 1 + np.nonzero(sizes > 0.002 * h * w)[0])
    cols = big.any(0)
    runs, inrun = [], False
    for x, v in enumerate(cols):
        if v and not inrun:
            s, inrun = x, True
        elif not v and inrun:
            runs.append([s, x]); inrun = False
    if inrun:
        runs.append([s, w])
    # merge the closest neighbours until n remain (a ship split by a dark gap)
    while len(runs) > n:
        gaps = [runs[i + 1][0] - runs[i][1] for i in range(len(runs) - 1)]
        i = int(np.argmin(gaps))
        runs[i] = [runs[i][0], runs[i + 1][1]]
        del runs[i + 1]
    if len(runs) < n:
        # ships touch (glow, growth): cut at the emptiest columns near even spacing
        proj = ndimage.uniform_filter1d(big.sum(0).astype(float), 9)
        x0, x1 = runs[0][0], runs[-1][1]
        span = x1 - x0
        cuts = []
        for k in range(1, n):
            c = x0 + span * k / n
            lo, hi = int(c - span * 0.09), int(c + span * 0.09)
            cuts.append(lo + int(np.argmin(proj[lo:hi])))
        edges = [x0] + cuts + [x1]
        runs = [[edges[i], edges[i + 1]] for i in range(n)]
    boxes = []
    for x0, x1 in runs:
        rows = big[:, x0:x1].any(1)
        ys = np.nonzero(rows)[0]
        boxes.append((x0, ys.min(), x1, ys.max() + 1))
    return boxes, big


def cell_mask(img, box, margin=10):
    """Crop around a box and return (crop, fg mask) with enclosed openings removed."""
    x0, y0, x1, y1 = box
    h, w, _ = img.shape
    X0, Y0, X1, Y1 = max(0, x0 - margin), max(0, y0 - margin), min(w, x1 + margin), min(h, y1 + margin)
    crop = img[Y0:Y1, X0:X1]
    ring = np.concatenate([crop[0], crop[-1], crop[:, 0], crop[:, -1]])
    bgc = np.median(ring, 0)
    near = np.abs(crop - bgc).sum(2) < 24
    lab, k = ndimage.label(near)
    sizes = ndimage.sum(near, lab, range(1, k + 1))
    border = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]])))
    bg = np.zeros_like(near)
    area = near.size
    for i, sz in enumerate(sizes, 1):
        if i in border or sz > 0.004 * area:
            bg |= lab == i
    fg = ~bg
    # drop specks (labels, sparks)
    lab, k = ndimage.label(fg)
    if k > 1:
        sizes = ndimage.sum(fg, lab, range(1, k + 1))
        fg = np.isin(lab, 1 + np.nonzero(sizes > 0.01 * sizes.max())[0])
    return crop, fg


def load_sprite(path):
    a = np.asarray(Image.open(path).convert("RGBA"))
    return a


def resize_mask(m, W, H):
    return np.asarray(Image.fromarray((m * 255).astype(np.uint8)).resize((W, H), Image.BILINEAR)) > 127


def place(src, ox, oy, shape):
    """Paste array src at (ox, oy) into a zero canvas of `shape` (clipped)."""
    out = np.zeros(shape, src.dtype)
    H, W = src.shape[:2]
    ys0, xs0 = max(0, oy), max(0, ox)
    ys1, xs1 = min(shape[0], oy + H), min(shape[1], ox + W)
    if ys1 > ys0 and xs1 > xs0:
        out[ys0:ys1, xs0:xs1] = src[ys0 - oy:ys1 - oy, xs0 - ox:xs1 - ox]
    return out


def fit(fg, va, scale_steps=9, stretch_steps=9, shift=4):
    """Best anisotropic scale + offset mapping crop mask `fg` onto sprite mask `va` (IoU)."""
    fy, fx = np.nonzero(fg)
    vy, vx = np.nonzero(va)
    sx = (vx.max() - vx.min() + 1) / (fx.max() - fx.min() + 1)
    sy = (vy.max() - vy.min() + 1) / (fy.max() - fy.min() + 1)
    base = sx
    best = None
    vcy, vcx = ndimage.center_of_mass(va)
    for s in np.linspace(base * 0.95, base * 1.05, scale_steps):
        for a in np.linspace(sy / sx * 0.95, sy / sx * 1.05, stretch_steps):
            W, H = max(1, int(round(fg.shape[1] * s))), max(1, int(round(fg.shape[0] * s * a)))
            m = resize_mask(fg, W, H)
            if not m.any():
                continue
            cy, cx = ndimage.center_of_mass(m)
            bx, by = int(round(vcx - cx)), int(round(vcy - cy))
            for dx in range(-shift, shift + 1, 2):
                for dy in range(-shift, shift + 1, 2):
                    c = place(m, bx + dx, by + dy, va.shape)
                    iou = (c & va).sum() / max(1, (c | va).sum())
                    if best is None or iou > best[0]:
                        best = (iou, s, a, bx + dx, by + dy, W, H)
    # final 1px refinement around the best offset
    iou, s, a, ox, oy, W, H = best
    m = resize_mask(fg, W, H)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            c = place(m, ox + dx, oy + dy, va.shape)
            v = (c & va).sum() / max(1, (c | va).sum())
            if v > best[0]:
                best = (v, s, a, ox + dx, oy + dy, W, H)
    return best


def render(crop, fg, sprite, params):
    """Resample crop into the sprite frame; alpha and fallback pixels from the vanilla sprite."""
    iou, s, a, ox, oy, W, H = params
    va = sprite[..., 3] > 127
    big = np.asarray(Image.fromarray(crop.astype(np.uint8)).resize((W, H), Image.LANCZOS))
    rgb = place(big, ox, oy, sprite.shape[:2] + (3,))
    cov = place(resize_mask(fg, W, H), ox, oy, va.shape)
    out = np.dstack([rgb, sprite[..., 3]]).astype(np.uint8)
    gap = (sprite[..., 3] > 0) & ~cov
    out[gap, :3] = sprite[gap, :3]
    stats = dict(iou=round(float(iou), 4), fill_px=int((gap & va).sum()),
                 clipped_pct=round(100.0 * (cov & ~va).sum() / max(1, cov.sum()), 2),
                 fill_pct=round(100.0 * (gap & va).sum() / max(1, va.sum()), 2))
    return out, stats


# ---------------------------------------------------------------- stage grading
# Converged sprites read orange at game scale; pull their warm hues towards red.
# Hues from REDDEN_FROM..REDDEN_TO degrees are compressed towards REDDEN_TARGET,
# full strength at the bottom of the range and fading out at the top, and their
# saturation is lifted slightly. Alpha is untouched.
REDDEN_TARGET = 356.0
REDDEN_FROM, REDDEN_TO = -15.0, 48.0
REDDEN_STRENGTH = 0.95
REDDEN_SAT = 1.35
REDDEN_DARKEN = 0.92  # value multiplier for the pixels the grade moves


def redden(rgba):
    """Return a copy of an RGBA uint8 image with orange tones shifted to red."""
    import cv2
    out = rgba.copy()
    rgb = rgba[..., :3]
    hsv = cv2.cvtColor(rgb, cv2.COLOR_RGB2HSV_FULL).astype(np.float32)  # h 0..255
    h = hsv[..., 0] * 360.0 / 256.0
    hs = np.where(h > 180.0, h - 360.0, h)          # signed degrees around red
    target = REDDEN_TARGET - 360.0                  # -4
    span = REDDEN_TO - REDDEN_FROM
    t = np.clip((hs - REDDEN_FROM) / span, 0.0, 1.0)
    w = REDDEN_STRENGTH * (1.0 - t) ** 0.5          # strong near red/orange, none by yellow
    inside = (hs >= REDDEN_FROM) & (hs <= REDDEN_TO)
    w = np.where(inside & (hs > target), w, 0.0)
    w = np.where(hs > 30.0, w * np.clip((REDDEN_TO - hs) / (REDDEN_TO - 30.0), 0, 1), w)
    new = hs + (target - hs) * w
    sat = hsv[..., 1] * (1.0 + (REDDEN_SAT - 1.0) * (w / REDDEN_STRENGTH))
    hsv[..., 0] = (np.mod(new, 360.0) * 256.0 / 360.0) % 256.0
    hsv[..., 1] = np.clip(sat, 0, 255)
    graded = cv2.cvtColor(hsv.astype(np.uint8), cv2.COLOR_HSV2RGB_FULL).astype(np.float32)
    moved = np.clip(np.abs(graded - rgb.astype(np.float32)).sum(-1, keepdims=True) / 30.0, 0.0, 1.0)
    graded *= 1.0 - moved * (1.0 - REDDEN_DARKEN)
    out[..., :3] = np.clip(graded, 0, 255).astype(np.uint8)
    return out
