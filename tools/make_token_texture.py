import os
import tempfile
from PIL import Image

SIZE = 16
img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
px = img.load()


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


for y in range(SIZE):
    for x in range(SIZE):
        d = abs(x - 7.5) + abs(y - 7.5)
        if d > 7.4:
            continue
        if d > 6.4:
            c = (4, 28, 26, 255)
        elif d > 3.7:
            t = (y - 1) / 13.0
            c = lerp((152, 247, 230), (22, 152, 136), t)
            if x + y <= 10:
                c = lerp(c, (230, 255, 250), 0.38)
            if x - y >= 3:
                c = lerp(c, (12, 118, 106), 0.38)
            if x + y >= 20:
                c = lerp(c, (10, 100, 92), 0.30)
        elif d > 3.0:
            c = (5, 42, 39, 255)
        else:
            t = (y - 4) / 8.0
            c = lerp((255, 236, 163), (224, 168, 60), t)
            if x + y <= 10:
                c = lerp(c, (255, 250, 225), 0.42)
            if x - y >= 3:
                c = lerp(c, (190, 130, 35), 0.38)
        px[x, y] = c

# crisp shine pixels on the top-left rim
px[5, 2] = (214, 255, 247, 255)
px[6, 2] = (255, 255, 255, 255)
px[4, 3] = (255, 255, 255, 255)
px[4, 4] = (214, 255, 247, 255)

out_dir = "src/main/resources/assets/fortuna/textures/item"
os.makedirs(out_dir, exist_ok=True)
img.save(os.path.join(out_dir, "fortuna_token.png"))
img.resize((256, 256), Image.NEAREST).save(os.path.join(tempfile.gettempdir(), "fortuna_token_preview.png"))
print(os.path.join(tempfile.gettempdir(), "fortuna_token_preview.png"))
print("saved")
