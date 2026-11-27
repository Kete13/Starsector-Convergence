"""Isolate the Converged weapon on an approved weapon sheet (right-hand column)."""
import cv2
import numpy as np
from scipy import ndimage


def _largest(mask):
    lab, n = ndimage.label(mask)
    if n == 0:
        return mask
    sizes = ndimage.sum(mask, lab, range(1, n + 1))
    return lab == (1 + int(np.argmax(sizes)))


def converged_weapon(img, rect=None, iters=6):
    """Return (crop_rgb, mask, box) for the weapon in the Converged column.

    rect: optional (x0, y0, x1, y1) as fractions of the sheet; default is the
    right-hand column without the title and label rows. GrabCut separates the
    weapon from the dark panel (colour model, not a fixed threshold), then the
    largest connected piece is kept.
    """
    h, w, _ = img.shape
    fx0, fy0, fx1, fy1 = rect or (0.675, 0.13, 0.985, 0.93)
    r = (int(fx0 * w), int(fy0 * h), int((fx1 - fx0) * w), int((fy1 - fy0) * h))
    cv2.setRNGSeed(0)  # GrabCut's colour model init is random; keep cuts reproducible
    bgr = cv2.cvtColor(img.astype(np.uint8), cv2.COLOR_RGB2BGR)
    mask = np.zeros((h, w), np.uint8)
    bgm, fgm = np.zeros((1, 65), np.float64), np.zeros((1, 65), np.float64)
    cv2.grabCut(bgr, mask, r, bgm, fgm, iters, cv2.GC_INIT_WITH_RECT)
    fg = (mask == cv2.GC_FGD) | (mask == cv2.GC_PR_FGD)
    fg = ndimage.binary_opening(fg, iterations=2)      # drop thin panel lines / text
    fg = _largest(fg)
    fg = ndimage.binary_fill_holes(ndimage.binary_closing(fg, iterations=3))
    ys, xs = np.nonzero(fg)
    pad = 4
    y0, y1 = max(0, ys.min() - pad), min(h, ys.max() + 1 + pad)
    x0, x1 = max(0, xs.min() - pad), min(w, xs.max() + 1 + pad)
    return img[y0:y1, x0:x1], fg[y0:y1, x0:x1], (x0, y0, x1, y1)
