"""Every sound of the mod, synthesised. Needs oggenc from vorbis-tools."""
import math, os, random, struct, subprocess, tempfile, wave
from pixel import ASSETS, path, save_json

RATE = 44100
SUBTITLES = {}


class Sound:
    def __init__(self, seconds):
        self.s = [0.0] * int(RATE * seconds)
        self.r = random.Random(len(self.s))

    def bell(self, start, f, vol=1, decay=6, bright=1):
        """A struck crystal: its overtones are not even multiples, which makes it sound like glass."""
        for ratio, v, d in ((1, 1, 1), (2.76, .42 * bright, 1.9), (5.4, .18 * bright, 3), (8.93, .08 * bright, 4.5)):
            if f * ratio > 16000:
                continue
            w, k = 2 * math.pi * f * ratio / RATE, decay * d / RATE
            for i in range(int(start * RATE), len(self.s)):
                n = i - int(start * RATE)
                self.s[i] += vol * v * math.exp(-k * n) * math.sin(w * n) * min(1, n / 60)
        return self

    def sweep(self, start, length, f0, f1, vol=1, shape=1.0):
        phase, n = 0.0, int(length * RATE)
        for i in range(n):
            t = i / n
            phase += 2 * math.pi * (f0 * (f1 / f0) ** (t ** shape)) / RATE
            j = int(start * RATE) + i
            if j < len(self.s):
                self.s[j] += vol * math.sin(math.pi * t) ** 1.5 * (math.sin(phase) + .3 * math.sin(2 * phase))
        return self

    def wind(self, start, length, vol=1, dark=.06, rise=.5):
        """Filtered noise that swells and fades; rise is where the peak sits."""
        low = 0.0
        n = int(length * RATE)
        for i in range(n):
            t = i / n
            env = (t / rise if t < rise else (1 - t) / (1 - rise)) ** 1.6
            low += dark * (self.r.uniform(-1, 1) - low)
            j = int(start * RATE) + i
            if j < len(self.s):
                self.s[j] += low * vol * env / math.sqrt(dark)
        return self

    def click(self, start, f, vol=1, decay=60):
        for i in range(int(start * RATE), min(len(self.s), int((start + .15) * RATE))):
            t = i / RATE - start
            self.s[i] += vol * math.exp(-decay * t) * (math.sin(2 * math.pi * f * t) + .5 * math.sin(2 * math.pi * f * 2.3 * t) + .25 * self.r.uniform(-1, 1))
        return self

    def echo(self, delay=.09, back=.35, times=3):
        d = int(delay * RATE)
        for k in range(1, times + 1):
            for i in range(len(self.s) - 1, d * k - 1, -1):
                self.s[i] += self.s[i - d * k] * back ** k * .6
        return self

    def save(self, name, subtitle, loud=26000):
        n = len(self.s)
        for i in range(int(.03 * RATE)):
            self.s[n - 1 - i] *= i / (.03 * RATE)
        peak = max(map(abs, self.s))
        with tempfile.TemporaryDirectory() as d:
            with wave.open(d + "/a.wav", "wb") as w:
                w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
                w.writeframes(b"".join(struct.pack("<h", int(s / peak * loud)) for s in self.s))
            # Mono matters: Minecraft only places mono sounds in the world.
            subprocess.run(["oggenc", "--quiet", "-q", "5", "-o", path(ASSETS + f"/sounds/{name}.ogg"), d + "/a.wav"], check=True)
        SUBTITLES[name] = subtitle


def main():
    A = 440
    note = lambda n: A * 2 ** (n / 12)
    # Sunwise rises, widdershins falls.
    s = Sound(1.0)
    for i, n in enumerate((12, 16, 19, 24)):
        s.bell(i * .045, note(n), .9 - i * .1, 6)
    s.wind(0, .45, .5, .10, .3).sweep(0, .3, 300, 900, .25).echo().save("cast_sunwise", "cast")
    s = Sound(1.1)
    for i, n in enumerate((21, 17, 12, 9)):
        s.bell(i * .05, note(n), .7 + i * .1, 5, .7)
    s.wind(0, .55, .6, .04, .75).sweep(0, .4, 700, 160, .35).echo().save("cast_widdershins", "cast")
    s = Sound(.6)
    for i in range(5):
        s.click(i * .06 + s.r.uniform(0, .012), 270 - i * 30)
    s.bell(.02, note(3), .25, 12, .4).save("fizzle", "fizzle")
    s = Sound(.8)
    s.sweep(0, .22, 220, 2400, .7, .6).sweep(.16, .35, 2200, 400, .4).wind(0, .5, .6, .2, .4)
    s.bell(.18, note(24), .5, 8).echo(.07).save("blink", "blink")
    Sound(.35).bell(0, note(24), 1, 16, .6).save("dot", None, 15000)
    s = Sound(1.3)
    for i, n in enumerate((12, 19, 24, 28)):
        s.bell(i * .02, note(n), .8, 4)
    s.wind(0, .3, .3, .3, .2).echo(.11).save("ink", "ink", 22000)
    s = Sound(2.0)
    for i, n in enumerate((12, 16, 19, 23, 24, 28, 31)):
        s.bell(i * .075, note(n), .8, 3.4)
    s.sweep(0, .8, 500, 1600, .12).echo(.13, .45).save("learn", "learn")
    s = Sound(.55)
    s.wind(0, .32, 1, .5, .55).wind(.16, .3, .7, .35, .3).click(.3, 130, .25, 40).save("page", "page", 17000)
    s = Sound(1.9)
    s.sweep(0, 1.1, 130, 34, 1.4, .5).wind(0, 1.2, 1.2, .02, .06).wind(0, .5, .6, .3, .05)
    for i, n in enumerate((24, 19, 12, 7)):
        s.bell(.02 + i * .05, note(n), .35, 3)
    s.echo(.12, .4).save("zenith", "zenith", 30000)
    save_json(ASSETS + "/sounds.json", {k: {**({"subtitle": "subtitles.gyromancy." + v} if v else {}), "sounds": ["gyromancy:" + k]} for k, v in SUBTITLES.items()})
    print("ok sounds", len(SUBTITLES))


if __name__ == "__main__":
    main()
