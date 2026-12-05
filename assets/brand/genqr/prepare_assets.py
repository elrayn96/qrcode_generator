"""Create Android-sized derivatives from the approved references; no drawing changes."""
from pathlib import Path
import argparse
import numpy as np
from PIL import Image
from scipy.ndimage import binary_fill_holes, label

parser = argparse.ArgumentParser()
parser.add_argument("horizontal", type=Path)
parser.add_argument("symbol", type=Path)
args = parser.parse_args()
brand = Path(__file__).resolve().parent
res = brand.parents[2] / "apps/android/app/src/main/res"

def clean(source, name, preserve_white):
    img = Image.open(source).convert("RGB")
    img.save(brand / f"{name}-reference.png")
    rgb = np.array(img).astype(np.int16)
    chroma = rgb.max(axis=2) - rgb.min(axis=2)
    mask = chroma > 35
    labels, _ = label(mask)
    counts = np.bincount(labels.ravel())
    mask &= counts[labels] > 20
    alpha = binary_fill_holes(mask) if preserve_white else mask
    rgba = np.dstack((rgb.astype(np.uint8), alpha.astype(np.uint8)*255))
    result = Image.fromarray(rgba).crop(Image.fromarray(alpha.astype(np.uint8)*255).getbbox())
    result.save(brand / f"{name}.png")
    return result

clean(args.horizontal, "genqr-logo-horizontal", False)
symbol = clean(args.symbol, "genqr-symbol", True)
def padded(image, canvas, extent):
    out = Image.new("RGBA", (canvas, canvas))
    ratio = extent / max(image.size)
    fitted = image.resize(tuple(round(v*ratio) for v in image.size), Image.Resampling.LANCZOS)
    out.alpha_composite(fitted, ((canvas-fitted.width)//2, (canvas-fitted.height)//2))
    return out

symbol.thumbnail((384,384), Image.Resampling.LANCZOS)
padded(symbol, 192, 164).save(res / "drawable-nodpi/genqr_brand_symbol.png")
foreground = padded(symbol, 432, 184)
foreground.save(res / "drawable-nodpi/genqr_launcher_foreground.png")
pixels = np.array(foreground)
chroma = pixels[:,:,:3].max(axis=2).astype(int) - pixels[:,:,:3].min(axis=2)
pixels[:,:,3] = np.where(chroma > 35, pixels[:,:,3], 0)
pixels[:,:,:3] = 255
Image.fromarray(pixels).save(res / "drawable-nodpi/genqr_launcher_monochrome.png")
legacy = Image.new("RGBA", (192,192), "#FAF8FF")
legacy.alpha_composite(padded(symbol, 192, 138))
legacy.save(res / "mipmap-xxxhdpi/ic_launcher.png")
