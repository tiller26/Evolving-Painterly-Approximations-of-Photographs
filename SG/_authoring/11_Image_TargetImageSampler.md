# 11 — Walkthrough: `image/TargetImageSampler.java` (193 lines)

**Role:** analyse the target photo **once** at startup and answer two questions in O(1) afterwards:
1. *What colour is the target at canvas position (x, y)?* — `sampleColor`
2. *Which direction should a stroke point here to follow the image's edge?* — `sampleFlowAngleDegrees`

Plus: the average colour of the whole image (`getMeanColor`) and raw access (`getPixelReader`, `getWidth`, `getHeight`) for the fitness function.

**Theory you need for this file:** greyscale/luma, the Sobel operator, gradient direction vs edge direction, `atan2`. (See `01_Project_Idea_and_Theory` §4.2–4.3.)

---

## 1. Fields and constructor

@@CODE image/TargetImageSampler.java 1-46

- **L3–5** Imports `Image`, `PixelReader`, `Color` from JavaFX.
- **L7–11** Javadoc: "Analyses a target image once at startup so the rest of the pipeline can look up colour and edge-flow direction at any canvas coordinate instead of guessing them via random search." That is the whole philosophy: **pre-compute, then look up**.
- **L14** `final Image image` — the (re)loaded, correctly sized image. `final` = assigned once in the constructor.
- **L15** `final PixelReader reader` — the object used to read individual pixel colours from `image`.
- **L17–18** `width`, `height` — canvas size in pixels (800 × 600).
- **L20** `double[][] flowAngleDegrees` — a pre-computed 2-D table `[y][x]` holding one angle per pixel.
- **L21** `Color meanColor` — average colour of the picture.
- **L23–27** Constructor parameters: the source image and the desired size.
- **L29–30** Remember the size.
- **L32–38** `new Image(url, width, height, preserveRatio=false, smooth=true)`:
  - `sourceImage.getUrl()` — reload the file from its URL…
  - …at **exactly** `width × height` pixels. `false` = do **not** preserve aspect ratio (stretch to fit); `true` = use smooth (bilinear-style) resampling.
  - Why reload instead of using `sourceImage`? It guarantees the pixel grid is exactly the canvas size, so `reader.getColor(x, y)` for every canvas coordinate is valid.
- **L40** `reader = image.getPixelReader()`.
- **L42** `luma = computeLuma()` — a greyscale (brightness) copy of the image.
- **L44** `flowAngleDegrees = computeFlowAngles(luma)` — run Sobel on the greyscale to get edge directions.
- **L45** `meanColor = computeMeanColor()`.

> Note the order matters: `reader` must be set (L40) before `computeLuma()` uses it (L42).

---

## 2. Public lookup methods

@@CODE image/TargetImageSampler.java 48-95

- **L51–57 `sampleColor(x, y)`**
  - Strokes have **double** coordinates (e.g. 123.7), pixels are **ints**. `Math.round` picks the nearest pixel; `(int)` converts.
  - `clampX/clampY` (L88–94) force the index into `[0, width−1]` / `[0, height−1]`, because mutation or noise can place a stroke at x = 800.0 exactly or slightly outside, which would throw `IndexOutOfBounds` otherwise.
  - `reader.getColor(px, py)` returns the JavaFX `Color`.
- **L64–70 `sampleFlowAngleDegrees(x, y)`** — same rounding/clamping, then a table lookup `flowAngleDegrees[py][px]`. Note the **row-major order `[y][x]`**: first index = row = y.
- **L72–86** Simple getters. `getPixelReader()` is how `PyramidFitness` reads the target to build its pyramid.
- **L88–94 `clampX/clampY`** — `Math.max(0, Math.min(limit-1, v))` is the standard **clamp** idiom (also used as "clamp to edge" boundary handling for the filter below).

---

## 3. Luma (greyscale) image

@@CODE image/TargetImageSampler.java 96-113

- **L98** Allocate `luma[height][width]` of doubles.
- **L100–101** Nested loops over every pixel: outer = rows (y), inner = columns (x) — the cache-friendly order for row-major arrays.
- **L103** Read the pixel's colour.
- **L105–108** `luma = 0.299·R + 0.587·G + 0.114·B` — the **ITU-R BT.601 luma** formula. Why not a plain average (R+G+B)/3? Because the eye is far more sensitive to green than blue; this weighting matches perceived brightness, so edges the *eye* sees are the edges Sobel finds.
- **L112** Return the table.

**Why greyscale at all?** Sobel needs a *scalar* field (one number per pixel) to differentiate. Brightness is the usual choice.

---

## 4. Sobel edge-flow angles

@@CODE image/TargetImageSampler.java 115-146

- **L115–118 Javadoc:** "Sobel gradient direction at every pixel, rotated 90 degrees so it points along the edge rather than across it."
- **L121** Allocate the angle table.
- **L123–124** Loop over every pixel.
- **L126–127** `gx` and `gy` — horizontal and vertical brightness change at (x, y), from the Sobel kernels below.
- **L129–134** If both are tiny (|g| < 10⁻⁶) the pixel is in a **flat region** — there is no meaningful edge direction (and `atan2(0,0)` would return an arbitrary 0). Store `0.0` and `continue` to the next pixel. (So flat areas get strokes at 0°, i.e. horizontal.)
- **L136–139** `gradientAngle = Math.toDegrees(Math.atan2(gy, gx))`. `atan2(y, x)` gives the angle of the vector (gx, gy) in the correct quadrant (range −180…180). `toDegrees` converts from radians because strokes store degrees.
- **L141** `angles[y][x] = gradientAngle + 90.0` — **rotate by 90°.** The gradient points *across* the edge (direction of fastest brightness change); a stroke should travel *along* the edge, which is perpendicular. No need to wrap the result into 0…360 because the renderers only use `sin`/`cos`, which are periodic.

### The Sobel kernels explained

@@CODE image/TargetImageSampler.java 148-165

Sobel estimates the derivative by a weighted difference of neighbouring pixels. Write the 3×3 neighbourhood as

```
a b c        a=(x-1,y-1)  b=(x,y-1)  c=(x+1,y-1)
d e f        d=(x-1,y)    e=(x,y)    f=(x+1,y)
g h i        g=(x-1,y+1)  h=(x,y+1)  i=(x+1,y+1)
```

- **L150–152 `sobelX`** = `(c − a) + 2(f − d) + (i − g)` = right column minus left column, with the middle row weighted ×2. That is the kernel `[-1 0 1; -2 0 2; -1 0 1]`. It responds to **vertical edges** (brightness changing left→right).
- **L157–159 `sobelY`** = `(g − a) + 2(h − b) + (i − c)` = bottom row minus top row, middle column ×2. Kernel `[-1 -2 -1; 0 0 0; 1 2 1]`. It responds to **horizontal edges**.
- The ×2 weights make the centre row/column count more and give some **smoothing** against noise (a plain difference would be noisier).
- **L162–165 `sample(luma, x, y)`** — reads the luma table at a neighbour, **clamping** coordinates so pixels on the image border use their own edge value ("clamp-to-edge" boundary handling) rather than going out of bounds.
- Result is **not divided by 8** — only the *direction* (`atan2`) is used, and scaling both components equally doesn't change the angle.

**Why Sobel and not Canny/Scharr/structure tensor?** Sobel is the simplest standard gradient operator, cheap (one pass), and gives exactly what is needed — a direction per pixel. (A *structure tensor* would give smoother, more robust flow fields; that would be a natural improvement.)

---

## 5. Mean colour

@@CODE image/TargetImageSampler.java 167-193

- **L169–171** Accumulators `r, g, b`.
- **L173** `count = width × height` (int; 480,000 fits easily).
- **L175–184** Sum each channel over all pixels.
- **L186–190** `Color.color(r/count, g/count, b/count)` — the average colour.

**What it's used for:** `EvolutionRunner.beginStage` makes both renderers' **starting canvas** this colour instead of white. [Code says] "transparent strokes start building on a base tone that's already approximately right" — which gives the GA a big head-start: at generation 0 the error is already that of a flat average-colour image, instead of a white page.

(Averaging is done in the stored sRGB values, not in linear light — fine for a starting tone.)

---

## Likely questions on this file
- *Why precompute instead of computing when needed?* Sobel for a pixel costs ~20 reads; strokes are queried thousands of times per generation (mutation + creation). A table makes each query O(1).
- *Why +90°?* Gradient ⟂ edge; strokes should follow edges.
- *Why clamp?* Positions are doubles that mutation can push to the canvas edge; and Sobel needs neighbours of border pixels.
- *What happens in flat regions?* Angle 0 — arbitrary but harmless; noise (σ = 10° at birth, 15° in mutation) plus other mutations still vary it.
- *Thread-safety?* All fields are `final` and the arrays are written only in the constructor, so concurrent **reads** from the parallel streams are safe.
