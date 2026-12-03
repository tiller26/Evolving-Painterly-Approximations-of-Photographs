# 11 — Walkthrough: `image/TargetImageSampler.java` (193 lines)

**Role:** analyse the target photo **once** at startup and answer two questions in O(1) afterwards:
1. *What colour is the target at canvas position (x, y)?* — `sampleColor`
2. *Which direction should a stroke point here to follow the image's edge?* — `sampleFlowAngleDegrees`

Plus: the average colour of the whole image (`getMeanColor`) and raw access (`getPixelReader`, `getWidth`, `getHeight`) for the fitness function.

**Theory you need for this file:** greyscale/luma, the Sobel operator, gradient direction vs edge direction, `atan2`. (See `01_Project_Idea_and_Theory` §4.2–4.3.)

---

## 1. Fields and constructor

```java
// image/TargetImageSampler.java  (lines 1-46)
 1 | package src.image;
 2 | 
 3 | import javafx.scene.image.Image;
 4 | import javafx.scene.image.PixelReader;
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | /**
 8 |  * Analyses a target image once at startup so the rest of the
 9 |  * pipeline can look up colour and edge-flow direction at any
10 |  * canvas coordinate instead of guessing them via random search.
11 |  */
12 | public class TargetImageSampler {
13 | 
14 |     private final Image image;
15 |     private final PixelReader reader;
16 | 
17 |     private final int width;
18 |     private final int height;
19 | 
20 |     private final double[][] flowAngleDegrees;
21 |     private final Color meanColor;
22 | 
23 |     public TargetImageSampler(
24 |             Image sourceImage,
25 |             int width,
26 |             int height
27 |     ) {
28 | 
29 |         this.width = width;
30 |         this.height = height;
31 | 
32 |         this.image = new Image(
33 |                 sourceImage.getUrl(),
34 |                 width,
35 |                 height,
36 |                 false,
37 |                 true
38 |         );
39 | 
40 |         this.reader = image.getPixelReader();
41 | 
42 |         double[][] luma = computeLuma();
43 | 
44 |         this.flowAngleDegrees = computeFlowAngles(luma);
45 |         this.meanColor = computeMeanColor();
46 |     }
```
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

```java
// image/TargetImageSampler.java  (lines 48-95)
48 |     /**
49 |      * Colour of the target image at the given canvas position.
50 |      */
51 |     public Color sampleColor(double x, double y) {
52 | 
53 |         int px = clampX((int) Math.round(x));
54 |         int py = clampY((int) Math.round(y));
55 | 
56 |         return reader.getColor(px, py);
57 |     }
58 | 
59 |     /**
60 |      * Direction (degrees) that a stroke should travel to run
61 |      * along the local edge/flow of the target image, i.e.
62 |      * perpendicular to the brightness gradient at this point.
63 |      */
64 |     public double sampleFlowAngleDegrees(double x, double y) {
65 | 
66 |         int px = clampX((int) Math.round(x));
67 |         int py = clampY((int) Math.round(y));
68 | 
69 |         return flowAngleDegrees[py][px];
70 |     }
71 | 
72 |     public Color getMeanColor() {
73 |         return meanColor;
74 |     }
75 | 
76 |     public PixelReader getPixelReader() {
77 |         return reader;
78 |     }
79 | 
80 |     public int getWidth() {
81 |         return width;
82 |     }
83 | 
84 |     public int getHeight() {
85 |         return height;
86 |     }
87 | 
88 |     private int clampX(int x) {
89 |         return Math.max(0, Math.min(width - 1, x));
90 |     }
91 | 
92 |     private int clampY(int y) {
93 |         return Math.max(0, Math.min(height - 1, y));
94 |     }
95 | 
```
- **L51–57 `sampleColor(x, y)`**
  - Strokes have **double** coordinates (e.g. 123.7), pixels are **ints**. `Math.round` picks the nearest pixel; `(int)` converts.
  - `clampX/clampY` (L88–94) force the index into `[0, width−1]` / `[0, height−1]`, because mutation or noise can place a stroke at x = 800.0 exactly or slightly outside, which would throw `IndexOutOfBounds` otherwise.
  - `reader.getColor(px, py)` returns the JavaFX `Color`.
- **L64–70 `sampleFlowAngleDegrees(x, y)`** — same rounding/clamping, then a table lookup `flowAngleDegrees[py][px]`. Note the **row-major order `[y][x]`**: first index = row = y.
- **L72–86** Simple getters. `getPixelReader()` is how `PyramidFitness` reads the target to build its pyramid.
- **L88–94 `clampX/clampY`** — `Math.max(0, Math.min(limit-1, v))` is the standard **clamp** idiom (also used as "clamp to edge" boundary handling for the filter below).

---

## 3. Luma (greyscale) image

```java
// image/TargetImageSampler.java  (lines 96-113)
 96 |     private double[][] computeLuma() {
 97 | 
 98 |         double[][] luma = new double[height][width];
 99 | 
100 |         for (int y = 0; y < height; y++) {
101 |             for (int x = 0; x < width; x++) {
102 | 
103 |                 Color c = reader.getColor(x, y);
104 | 
105 |                 luma[y][x] =
106 |                         0.299 * c.getRed()
107 |                         + 0.587 * c.getGreen()
108 |                         + 0.114 * c.getBlue();
109 |             }
110 |         }
111 | 
112 |         return luma;
113 |     }
```
- **L98** Allocate `luma[height][width]` of doubles.
- **L100–101** Nested loops over every pixel: outer = rows (y), inner = columns (x) — the cache-friendly order for row-major arrays.
- **L103** Read the pixel's colour.
- **L105–108** `luma = 0.299·R + 0.587·G + 0.114·B` — the **ITU-R BT.601 luma** formula. Why not a plain average (R+G+B)/3? Because the eye is far more sensitive to green than blue; this weighting matches perceived brightness, so edges the *eye* sees are the edges Sobel finds.
- **L112** Return the table.

**Why greyscale at all?** Sobel needs a *scalar* field (one number per pixel) to differentiate. Brightness is the usual choice.

---

## 4. Sobel edge-flow angles

```java
// image/TargetImageSampler.java  (lines 115-146)
115 |     /**
116 |      * Sobel gradient direction at every pixel, rotated 90
117 |      * degrees so it points along the edge rather than across it.
118 |      */
119 |     private double[][] computeFlowAngles(double[][] luma) {
120 | 
121 |         double[][] angles = new double[height][width];
122 | 
123 |         for (int y = 0; y < height; y++) {
124 |             for (int x = 0; x < width; x++) {
125 | 
126 |                 double gx = sobelX(luma, x, y);
127 |                 double gy = sobelY(luma, x, y);
128 | 
129 |                 if (Math.abs(gx) < 1e-6
130 |                         && Math.abs(gy) < 1e-6) {
131 | 
132 |                     angles[y][x] = 0.0;
133 |                     continue;
134 |                 }
135 | 
136 |                 double gradientAngle =
137 |                         Math.toDegrees(
138 |                                 Math.atan2(gy, gx)
139 |                         );
140 | 
141 |                 angles[y][x] = gradientAngle + 90.0;
142 |             }
143 |         }
144 | 
145 |         return angles;
146 |     }
```
- **L115–118 Javadoc:** "Sobel gradient direction at every pixel, rotated 90 degrees so it points along the edge rather than across it."
- **L121** Allocate the angle table.
- **L123–124** Loop over every pixel.
- **L126–127** `gx` and `gy` — horizontal and vertical brightness change at (x, y), from the Sobel kernels below.
- **L129–134** If both are tiny (|g| < 10⁻⁶) the pixel is in a **flat region** — there is no meaningful edge direction (and `atan2(0,0)` would return an arbitrary 0). Store `0.0` and `continue` to the next pixel. (So flat areas get strokes at 0°, i.e. horizontal.)
- **L136–139** `gradientAngle = Math.toDegrees(Math.atan2(gy, gx))`. `atan2(y, x)` gives the angle of the vector (gx, gy) in the correct quadrant (range −180…180). `toDegrees` converts from radians because strokes store degrees.
- **L141** `angles[y][x] = gradientAngle + 90.0` — **rotate by 90°.** The gradient points *across* the edge (direction of fastest brightness change); a stroke should travel *along* the edge, which is perpendicular. No need to wrap the result into 0…360 because the renderers only use `sin`/`cos`, which are periodic.

### The Sobel kernels explained

```java
// image/TargetImageSampler.java  (lines 148-165)
148 |     private double sobelX(double[][] luma, int x, int y) {
149 | 
150 |         return sample(luma, x + 1, y - 1) - sample(luma, x - 1, y - 1)
151 |                 + 2 * sample(luma, x + 1, y) - 2 * sample(luma, x - 1, y)
152 |                 + sample(luma, x + 1, y + 1) - sample(luma, x - 1, y + 1);
153 |     }
154 | 
155 |     private double sobelY(double[][] luma, int x, int y) {
156 | 
157 |         return sample(luma, x - 1, y + 1) - sample(luma, x - 1, y - 1)
158 |                 + 2 * sample(luma, x, y + 1) - 2 * sample(luma, x, y - 1)
159 |                 + sample(luma, x + 1, y + 1) - sample(luma, x + 1, y - 1);
160 |     }
161 | 
162 |     private double sample(double[][] luma, int x, int y) {
163 | 
164 |         return luma[clampY(y)][clampX(x)];
165 |     }
```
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

```java
// image/TargetImageSampler.java  (lines 167-193)
167 |     private Color computeMeanColor() {
168 | 
169 |         double r = 0;
170 |         double g = 0;
171 |         double b = 0;
172 | 
173 |         int count = width * height;
174 | 
175 |         for (int y = 0; y < height; y++) {
176 |             for (int x = 0; x < width; x++) {
177 | 
178 |                 Color c = reader.getColor(x, y);
179 | 
180 |                 r += c.getRed();
181 |                 g += c.getGreen();
182 |                 b += c.getBlue();
183 |             }
184 |         }
185 | 
186 |         return Color.color(
187 |                 r / count,
188 |                 g / count,
189 |                 b / count
190 |         );
191 |     }
192 | 
193 | }
```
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
