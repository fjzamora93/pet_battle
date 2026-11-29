#!/usr/bin/env python3
"""Amplía una imagen ×4 con Real-ESRGAN: reconstruye bordes nítidos en vez de emborronarlos
al ampliar.

Uso:
    python3 tools/bird_sprites/upscale.py PESOS.pth ENTRADA.png SALIDA.png

PESOS: de las versiones publicadas de Real-ESRGAN (https://github.com/xinntao/Real-ESRGAN/releases):
RealESRGAN_x4plus.pth (v0.1.0, general) o RealESRGAN_x4plus_anime_6B.pth (v0.2.2.4, para
dibujos; alisa las texturas). No se guardan en el repositorio.
Se carga con `weights_only=True` (solo los pesos, nunca código). Funciona en CPU: procesa la
imagen por trozos solapados para no gastar mucha memoria.
"""
import sys

import numpy as np
import torch
from PIL import Image
from torch import nn
from torch.nn import functional as F

TILE = 192  # lado de cada trozo (px de la entrada)
PAD = 16  # solape entre trozos, para que no se noten las costuras


class ResidualDenseBlock(nn.Module):
    def __init__(self, nf=64, gc=32):
        super().__init__()
        self.conv1 = nn.Conv2d(nf, gc, 3, 1, 1)
        self.conv2 = nn.Conv2d(nf + gc, gc, 3, 1, 1)
        self.conv3 = nn.Conv2d(nf + 2 * gc, gc, 3, 1, 1)
        self.conv4 = nn.Conv2d(nf + 3 * gc, gc, 3, 1, 1)
        self.conv5 = nn.Conv2d(nf + 4 * gc, nf, 3, 1, 1)
        self.lrelu = nn.LeakyReLU(0.2, inplace=True)

    def forward(self, x):
        x1 = self.lrelu(self.conv1(x))
        x2 = self.lrelu(self.conv2(torch.cat((x, x1), 1)))
        x3 = self.lrelu(self.conv3(torch.cat((x, x1, x2), 1)))
        x4 = self.lrelu(self.conv4(torch.cat((x, x1, x2, x3), 1)))
        x5 = self.conv5(torch.cat((x, x1, x2, x3, x4), 1))
        return x5 * 0.2 + x


class RRDB(nn.Module):
    def __init__(self, nf, gc=32):
        super().__init__()
        self.rdb1 = ResidualDenseBlock(nf, gc)
        self.rdb2 = ResidualDenseBlock(nf, gc)
        self.rdb3 = ResidualDenseBlock(nf, gc)

    def forward(self, x):
        return self.rdb3(self.rdb2(self.rdb1(x))) * 0.2 + x


class RRDBNet(nn.Module):
    """La red de Real-ESRGAN (ESRGAN), ×4."""

    def __init__(self, num_block=6, nf=64, gc=32):
        super().__init__()
        self.conv_first = nn.Conv2d(3, nf, 3, 1, 1)
        self.body = nn.Sequential(*[RRDB(nf, gc) for _ in range(num_block)])
        self.conv_body = nn.Conv2d(nf, nf, 3, 1, 1)
        self.conv_up1 = nn.Conv2d(nf, nf, 3, 1, 1)
        self.conv_up2 = nn.Conv2d(nf, nf, 3, 1, 1)
        self.conv_hr = nn.Conv2d(nf, nf, 3, 1, 1)
        self.conv_last = nn.Conv2d(nf, 3, 3, 1, 1)
        self.lrelu = nn.LeakyReLU(0.2, inplace=True)

    def forward(self, x):
        feat = self.conv_first(x)
        feat = feat + self.conv_body(self.body(feat))
        feat = self.lrelu(self.conv_up1(F.interpolate(feat, scale_factor=2, mode="nearest")))
        feat = self.lrelu(self.conv_up2(F.interpolate(feat, scale_factor=2, mode="nearest")))
        return self.conv_last(self.lrelu(self.conv_hr(feat)))


def load(weights):
    state = torch.load(weights, map_location="cpu", weights_only=True)
    state = state.get("params_ema", state.get("params", state))
    # Cuántos bloques tiene la red (6 en el modelo anime, 23 en el general), por los pesos.
    blocks = 1 + max(int(k.split(".")[1]) for k in state if k.startswith("body."))
    net = RRDBNet(num_block=blocks)
    net.load_state_dict(state)
    return net.eval()


@torch.no_grad()
def upscale(net, img):
    x = torch.from_numpy(np.asarray(img.convert("RGB"), dtype=np.float32) / 255).permute(2, 0, 1)[None]
    _, _, h, w = x.shape
    out = torch.zeros(1, 3, h * 4, w * 4)
    for y0 in range(0, h, TILE):
        for x0 in range(0, w, TILE):
            ya, yb = max(0, y0 - PAD), min(h, y0 + TILE + PAD)
            xa, xb = max(0, x0 - PAD), min(w, x0 + TILE + PAD)
            res = net(x[:, :, ya:yb, xa:xb])
            ty, tx = (y0 - ya) * 4, (x0 - xa) * 4
            th, tw = (min(h, y0 + TILE) - y0) * 4, (min(w, x0 + TILE) - x0) * 4
            out[:, :, y0 * 4:y0 * 4 + th, x0 * 4:x0 * 4 + tw] = res[:, :, ty:ty + th, tx:tx + tw]
    arr = (out[0].permute(1, 2, 0).clamp(0, 1).numpy() * 255).round().astype(np.uint8)
    return Image.fromarray(arr)


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    torch.set_num_threads(max(1, torch.get_num_threads()))
    upscale(load(sys.argv[1]), Image.open(sys.argv[2])).save(sys.argv[3])
