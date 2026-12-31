"""Recorta el botón "Volver" del registro (login-26) como textura sin texto, y su flecha aparte."""
from PIL import Image, ImageDraw, ImageEnhance

SRC = "login-26/client/src/main/resources/assets/aetherium_auth/textures/register.png"
OUT = "client-fabric/src/main/resources/assets/aetherium/textures/gui/button/"
import os
os.makedirs(OUT, exist_ok=True)
src = Image.open(SRC).convert("RGBA")

def cut(box, polygon, scale=8):
    part = src.crop(box)
    mask = Image.new("L", (part.width * scale, part.height * scale), 0)
    ImageDraw.Draw(mask).polygon([(x * scale, y * scale) for x, y in polygon], fill=255)
    part.putalpha(mask.resize(part.size, Image.LANCZOS))
    return part

frame = cut((22, 823, 273, 896), [(32, 0), (218, 0), (233, 13), (240, 24), (251, 36), (241, 48),
                                   (233, 59), (216, 73), (35, 73), (18, 58), (9, 48), (0, 36),
                                   (11, 22), (16, 13)])
# Extremos + una franja central sin flecha ni letras, que el juego estira.
w, h = frame.size
plate = Image.new("RGBA", (110, h))
plate.paste(frame.crop((0, 0, 44, h)), (0, 0))
plate.paste(frame.crop((86, 0, 108, h)), (44, 0))
plate.paste(frame.crop((w - 44, 0, w, h)), (66, 0))
plate = plate.resize((82, 55), Image.LANCZOS)
plate.save(OUT + "plate.png")
alpha = plate.getchannel("A")
# Variantes: resaltada (ratón encima) y apagada (no disponible o pestaña elegida).
for name, color, light in (("plate_hover", 1.15, 1.35), ("plate_off", 0.35, 0.62)):
    variant = ImageEnhance.Brightness(ImageEnhance.Color(plate.convert("RGB")).enhance(color)).enhance(light).convert("RGBA")
    variant.putalpha(alpha)
    variant.save(OUT + name + ".png")

arrow = cut((68, 846, 104, 876), [(0.7, 14), (17, 0.7), (17, 9.5), (31, 9.5), (35, 20.5),
                                  (17, 20.5), (17, 29)])
arrow.save(OUT + "arrow.png")
