import os
from PIL import Image, ImageDraw

PROJECT_DIR = r"E:\cursorProject\mc-cn-timer"
ICON_PATH = os.path.join(PROJECT_DIR, "src", "shell", "resources", "assets", "cntimer", "icon.png")
HUB_ICON_PATH = r"E:\cursorProject\mc-cn-hub\src\hot\resources\assets\cnhub\textures\gui\icons\cntimer.png"
os.makedirs(os.path.dirname(ICON_PATH), exist_ok=True)


def make_icon_64():
    # Draw crisp 16x16 pixel-art desktop stopwatch icon, then NEAREST scale x4 -> 64x64!
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Dark rounded background tile
    d.rectangle([1, 1, 14, 14], fill=(16, 20, 28, 255))
    d.rectangle([0, 2, 15, 13], fill=(16, 20, 28, 255))
    d.rectangle([2, 0, 13, 15], fill=(16, 20, 28, 255))

    # Top buttons (Left = Red Reset, Right = Green Start)
    d.rectangle([3, 2, 5, 3], fill=(214, 66, 58, 255))
    d.rectangle([10, 2, 12, 3], fill=(54, 196, 124, 255))

    # Matte graphite timer body
    d.rectangle([2, 4, 13, 11], fill=(56, 62, 74, 255))
    d.rectangle([3, 5, 12, 10], fill=(12, 16, 22, 255))

    # Glowing emerald digital "00:00" pixels inside screen
    glow = (80, 245, 168, 255)
    for x in (4, 6, 9, 11):
        d.rectangle([x, 6, x, 9], fill=glow)
    d.point((5, 6), fill=glow)
    d.point((5, 9), fill=glow)
    d.point((10, 6), fill=glow)
    d.point((10, 9), fill=glow)
    # Center colon dots
    d.point((7, 7), fill=(255, 204, 88, 255))
    d.point((7, 9), fill=(255, 204, 88, 255))

    # Base stand + brass accent bar
    d.rectangle([2, 12, 13, 13], fill=(38, 42, 50, 255))
    d.rectangle([4, 13, 11, 13], fill=(216, 174, 92, 255))

    out = img.resize((64, 64), Image.NEAREST)
    out.save(ICON_PATH)
    print(f"[Assets] Saved 64x64 pixel-art icon: {ICON_PATH}")
    if os.path.isdir(os.path.dirname(HUB_ICON_PATH)):
        out.save(HUB_ICON_PATH)
        print(f"[Assets] Synced icon to mc-cn-hub: {HUB_ICON_PATH}")


if __name__ == "__main__":
    make_icon_64()
