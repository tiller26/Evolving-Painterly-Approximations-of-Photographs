# 13 — Walkthrough: the `fitness` package

**Role:** score an `Individual`. **Lower = better** (it is an *error*).
**Three files:** `FitnessFunction` (interface), `PixelFitness` (the first, simple version — unused now), `PyramidFitness` (the real one).

This is the **objective function** of the optimisation problem — the most examinable file after `EvolutionRunner`.

---

# 1. `FitnessFunction.java` (9 lines) — the contract

```java
// fitness/FitnessFunction.java  (lines 1-10)
 1 | package src.fitness;
 2 | 
 3 | import src.model.Individual;
 4 | 
 5 | public interface FitnessFunction {
 6 | 
 7 |     double calculateFitness(
 8 |             Individual individual
 9 |     );
10 | }
```
- **L5** `public interface FitnessFunction` — an interface: a promise of behaviour with no implementation.
- **L7–9** One method: `double calculateFitness(Individual individual)`.

**Why an interface?** The **Strategy pattern**: `EvolutionEngine` only knows "something that scores an individual". You can swap `PixelFitness` ↔ `PyramidFitness` (or anything else) without editing the engine. That is how the project evolved from a simple metric to a pyramid metric without rewriting the GA.

---

# 2. `PixelFitness.java` (83 lines) — version 1: full-resolution squared error

```java
// fitness/PixelFitness.java  (lines 1-28)
 1 | package src.fitness;
 2 | 
 3 | import javafx.scene.image.Image;
 4 | import javafx.scene.image.PixelReader;
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | import src.image.TargetImageSampler;
 8 | import src.model.Individual;
 9 | import src.rendering.CanvasRenderer;
10 | 
11 | public class PixelFitness implements FitnessFunction {
12 | 
13 |     private TargetImageSampler targetSampler;
14 |     private CanvasRenderer renderer;
15 | 
16 |     public PixelFitness(
17 |             TargetImageSampler targetSampler,
18 |             CanvasRenderer renderer
19 |     ) {
20 | 
21 |         this.targetSampler = targetSampler;
22 |         this.renderer = renderer;
23 |     }
24 | 
25 |     @Override
26 |     public double calculateFitness(
27 |             Individual individual
28 |     ) {
```
- **L11** `implements FitnessFunction` — fulfils the contract.
- **L13–14** Needs the target sampler (to read the target) and a **JavaFX** `CanvasRenderer` (to draw the candidate).
- **L16–23** Constructor stores both.

```java
// fitness/PixelFitness.java  (lines 30-83)
30 |         // Render candidate painting
31 |         Image candidateImage =
32 |                 renderer.renderToImage(individual);
33 | 
34 |         int width =
35 |                 targetSampler.getWidth();
36 | 
37 |         int height =
38 |                 targetSampler.getHeight();
39 | 
40 |         PixelReader targetReader =
41 |                 targetSampler.getPixelReader();
42 | 
43 |         PixelReader candidateReader =
44 |                 candidateImage.getPixelReader();
45 | 
46 |         double totalError = 0.0;
47 | 
48 |         /*
49 |          * Compare every pixel.
50 |          */
51 |         for (int y = 0; y < height; y++) {
52 | 
53 |             for (int x = 0; x < width; x++) {
54 | 
55 |                 Color target =
56 |                         targetReader.getColor(x, y);
57 | 
58 |                 Color candidate =
59 |                         candidateReader.getColor(x, y);
60 | 
61 |                 double redDifference =
62 |                         target.getRed()
63 |                         - candidate.getRed();
64 | 
65 |                 double greenDifference =
66 |                         target.getGreen()
67 |                         - candidate.getGreen();
68 | 
69 |                 double blueDifference =
70 |                         target.getBlue()
71 |                         - candidate.getBlue();
72 | 
73 |                 double error =
74 |                         (redDifference * redDifference)
75 |                         + (greenDifference * greenDifference)
76 |                         + (blueDifference * blueDifference);
77 | 
78 |                 totalError += error;
79 |             }
80 |         }
81 | 
82 |         return totalError;
83 |     }
```
- **L31–32** Render the candidate to an image (proxy mode via `CanvasRenderer.renderToImage`).
- **L34–44** Width/height and the two `PixelReader`s (target & candidate).
- **L46** `totalError = 0`.
- **L51–80** Visit **every pixel**: read both colours (L55–59), take per-channel differences (L61–71), form the **squared Euclidean RGB distance** `dr² + dg² + db²` (L73–76), accumulate (L78).
- **L82** return the **sum** (not the mean).

**Why was it replaced?**
1. **Single resolution** → weak signal for large-scale layout (see pyramid rationale).
2. **Channels weighted equally** (no luma weighting) and **no ROI**.
3. **JavaFX Canvas** → must run on the FX thread → cannot be parallelised.
4. `reader.getColor` allocates a `Color` object per pixel (×2 per pixel × 480,000 pixels × every individual) → heavy garbage.
5. Not normalised (the scale depends on image size).

It is kept in the repo as the **baseline/first iteration**; `EvolutionRunner` does not use it.

---

# 3. `PyramidFitness.java` (457 lines) — the real objective function

## 3.1 The formula (learn this by heart)

For each pyramid level ℓ from `minLevel` to 3, with target image `T_ℓ`, candidate image `C_ℓ` (both downsampled by ×2^ℓ using box averaging) and ROI weight map `W_ℓ`:

```
E_ℓ = ( Σ_{y,x}  W_ℓ(y,x) · [ 0.299·(T_r − C_r)² + 0.587·(T_g − C_g)² + 0.114·(T_b − C_b)² ] )  /  Σ_{y,x} W_ℓ(y,x)

fitness = Σ_{ℓ = minLevel}^{3}  E_ℓ   +   painterlyWeight × 0.05 × painterlyPenalty(individual)
```

Everything in the file implements this.

## 3.2 Constants and fields

```java
// fitness/PyramidFitness.java  (lines 1-56)
 1 | package src.fitness;
 2 | 
 3 | import java.awt.image.BufferedImage;
 4 | import java.util.Arrays;
 5 | 
 6 | import javafx.scene.image.PixelReader;
 7 | import javafx.scene.paint.Color;
 8 | 
 9 | import src.image.TargetImageSampler;
10 | import src.model.BrushStroke;
11 | import src.model.Individual;
12 | import src.rendering.FastCanvasRenderer;
13 | 
14 | /**
15 |  * Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution
16 |  * pixel error alone gives a weak signal about large-scale
17 |  * composition, so error is measured at coarser downsampled
18 |  * levels too and summed across levels. RGB channels are
19 |  * luma-weighted so error in perceptually brighter channels
20 |  * counts more. An optional per-pixel ROI weight (e.g. from an
21 |  * interactive brush) further upweights regions the user cares
22 |  * about most.
23 |  *
24 |  * Renders candidates via FastCanvasRenderer (Java2D/BufferedImage)
25 |  * rather than a JavaFX Canvas, so this class has no JavaFX
26 |  * Application Thread dependency and calculateFitness() is safe to
27 |  * call concurrently across a population (see
28 |  * EvolutionEngine.evaluatePopulation).
29 |  */
30 | public class PyramidFitness implements FitnessFunction {
31 | 
32 |     private static final int LEVELS = 4;
33 | 
34 |     private static final double LUMA_R = 0.299;
35 |     private static final double LUMA_G = 0.587;
36 |     private static final double LUMA_B = 0.114;
37 | 
38 |     // Reference values a "very painterly" individual is judged
39 |     // against: few strokes, long strokes, noticeably curved
40 |     // strokes. Chosen to be plausible targets given this project's
41 |     // stroke-count/length schedule, not hard limits - the penalty
42 |     // just keeps growing (via the min(...,1) clamp it doesn't, but
43 |     // the ratio can still exceed these) the further an individual
44 |     // is from them.
45 |     private static final double PAINTERLY_REFERENCE_STROKE_COUNT = 60;
46 |     private static final double PAINTERLY_REFERENCE_LENGTH = 110;
47 |     private static final double PAINTERLY_REFERENCE_CURVATURE = 0.35;
48 | 
49 |     /**
50 |      * How much a "very painterly" penalty can add to fitness at
51 |      * painterlyWeight=1, in the same units as pixel error. Chosen
52 |      * to be a real nudge without being able to swamp accuracy
53 |      * entirely, given this project's typical pixel-fitness values.
54 |      */
55 |     private static final double PAINTERLY_MAX_PENALTY = 0.05;
56 | 
```
- **L14–29 Javadoc:** "Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution pixel error alone gives a weak signal about large-scale composition, so error is measured at coarser downsampled levels too and summed across levels. RGB channels are luma-weighted … An optional per-pixel ROI weight … further upweights regions the user cares about most." Also: it renders through `FastCanvasRenderer`, so it has "no JavaFX Application Thread dependency and calculateFitness() is safe to call concurrently".
- **L32** `LEVELS = 4` → scales ÷1, ÷2, ÷4, ÷8.
- **L34–36** Luma weights 0.299 / 0.587 / 0.114 (sum = 1, so a pixel's weighted error stays within [0, 1]).
- **L38–47** Reference values for a "very painterly" picture: **60 strokes**, **average length 110**, **average |curvature| 0.35**.
- **L49–55** `PAINTERLY_MAX_PENALTY = 0.05`: the most the penalty can add (at slider = 1), "a real nudge without being able to swamp accuracy".

> *Note on the comment at L41–44:* it is garbled — what it means is that each penalty component is **clamped to [0,1]**, so the penalty cannot grow without bound.

```java
// fitness/PyramidFitness.java  (lines 57-97)
57 |     private final FastCanvasRenderer renderer;
58 | 
59 |     private final int fullWidth;
60 |     private final int fullHeight;
61 | 
62 |     private final int minLevel;
63 | 
64 |     /**
65 |      * 0 = fitness is pure pixel accuracy (the original behaviour).
66 |      * 1 = fitness also substantially rewards "painterly" traits:
67 |      * fewer, longer, more curved strokes. Set from the UI's
68 |      * faithful/painterly slider so the user sets the tradeoff and
69 |      * the GA optimizes it, rather than the user hand-picking
70 |      * individual strokes.
71 |      */
72 |     private final double painterlyWeight;
73 | 
74 |     private final int[] levelWidths = new int[LEVELS];
75 |     private final int[] levelHeights = new int[LEVELS];
76 | 
77 |     private final double[][][][] targetLevels = new double[LEVELS][][][];
78 |     private final double[][][] weightLevels = new double[LEVELS][][];
79 |     private final double[] totalWeightPerLevel = new double[LEVELS];
80 | 
81 |     /**
82 |      * One set of per-level candidate buffers per worker thread,
83 |      * overwritten and reused on every evaluation instead of
84 |      * allocated fresh. The full-resolution level alone is ~11MB
85 |      * (800x600x3 doubles); reallocating that per individual per
86 |      * generation is what drove a long run into a native
87 |      * out-of-memory crash from GC churn, not a logic bug.
88 |      */
89 |     private final ThreadLocal<double[][][][]> scratchCandidateLevels =
90 |             ThreadLocal.withInitial(() -> {
91 |                 double[][][][] levels = new double[LEVELS][][][];
92 |                 for (int level = 0; level < LEVELS; level++) {
93 |                     levels[level] = new double[levelHeights[level]]
94 |                             [levelWidths[level]][3];
95 |                 }
96 |                 return levels;
97 |             });
```
- **L57** `FastCanvasRenderer renderer` — the Java2D renderer.
- **L59–60** full-resolution size; **L62** `minLevel` — first level included; **L72** `painterlyWeight` (0…1; from the UI slider).
- **L74–75** `levelWidths[]`, `levelHeights[]` — size of each level.
- **L77** `targetLevels[level][y][x][channel]` — the **pre-computed target at each level** (4-D array: level → row → column → R/G/B).
- **L78** `weightLevels[level][y][x]` — ROI weights per level.
- **L79** `totalWeightPerLevel[level]` — Σ weights per level (the denominator).
- **L81–97** `ThreadLocal<double[][][][]> scratchCandidateLevels` — each thread gets its own set of buffers for the candidate's pyramid. Javadoc: the full-res level alone is "~11 MB (800×600×3 doubles)"; reallocating that per individual per generation drove the native OOM crash. `ThreadLocal.withInitial` allocates them once per thread, on first use, sized from `levelHeights/levelWidths`.

## 3.3 Constructors — precomputation

```java
// fitness/PyramidFitness.java  (lines 99-172)
 99 |     public PyramidFitness(
100 |             TargetImageSampler targetSampler,
101 |             FastCanvasRenderer renderer
102 |     ) {
103 |         this(targetSampler, renderer, null, 0, 0);
104 |     }
105 | 
106 |     /**
107 |      * @param roiWeight nullable full-resolution [y][x] weight
108 |      *        map; 1.0 everywhere is used when null.
109 |      * @param minLevel skips pyramid levels finer than this (0 =
110 |      *        full resolution, LEVELS-1 = coarsest) when summing
111 |      *        error. Early coarse-to-fine stages pass a higher
112 |      *        minLevel: comparing at full resolution is both the
113 |      *        most expensive part of an evaluation and, per the
114 |      *        pyramid rationale above, the weakest signal about
115 |      *        large-scale composition while strokes are still
116 |      *        coarse, so skipping it is a genuine speedup, not just
117 |      *        a lower-quality shortcut.
118 |      * @param painterlyWeight 0..1, see the field doc above.
119 |      */
120 |     public PyramidFitness(
121 |             TargetImageSampler targetSampler,
122 |             FastCanvasRenderer renderer,
123 |             double[][] roiWeight,
124 |             int minLevel,
125 |             double painterlyWeight
126 |     ) {
127 | 
128 |         this.renderer = renderer;
129 |         this.minLevel = minLevel;
130 |         this.painterlyWeight = painterlyWeight;
131 | 
132 |         this.fullWidth = targetSampler.getWidth();
133 |         this.fullHeight = targetSampler.getHeight();
134 | 
135 |         double[][] weight =
136 |                 roiWeight != null
137 |                 ? roiWeight
138 |                 : uniformWeight(fullWidth, fullHeight);
139 | 
140 |         for (int level = 0; level < LEVELS; level++) {
141 | 
142 |             int divisor = 1 << level;
143 | 
144 |             int w = Math.max(1, fullWidth / divisor);
145 |             int h = Math.max(1, fullHeight / divisor);
146 | 
147 |             levelWidths[level] = w;
148 |             levelHeights[level] = h;
149 | 
150 |             targetLevels[level] = downsampleRGB(
151 |                     targetSampler.getPixelReader(),
152 |                     fullWidth, fullHeight,
153 |                     w, h
154 |             );
155 | 
156 |             weightLevels[level] = downsampleScalar(
157 |                     weight,
158 |                     fullWidth, fullHeight,
159 |                     w, h
160 |             );
161 | 
162 |             double totalWeight = 0.0;
163 | 
164 |             for (int y = 0; y < h; y++) {
165 |                 for (int x = 0; x < w; x++) {
166 |                     totalWeight += weightLevels[level][y][x];
167 |                 }
168 |             }
169 | 
170 |             totalWeightPerLevel[level] = totalWeight;
171 |         }
172 |     }
```
- **L99–104** Short constructor → delegates with `roiWeight = null`, `minLevel = 0`, `painterlyWeight = 0` (the "original behaviour": pure pixel accuracy, all levels).
- **L106–119 Javadoc for the main constructor:**
  - `roiWeight` — nullable `[y][x]` full-res map; uniform 1.0 if null.
  - `minLevel` — skip finer levels; justified because full-res comparison is "the most expensive part of an evaluation and … the weakest signal about large-scale composition while strokes are still coarse, so skipping it is a genuine speedup, not just a lower-quality shortcut".
  - `painterlyWeight` — 0..1.
- **L128–130** store renderer, minLevel, painterlyWeight.
- **L132–133** full-resolution dimensions from the sampler.
- **L135–138** `weight` = given ROI map, or `uniformWeight` (all 1.0).
- **L140** loop over the 4 levels.
- **L142** `divisor = 1 << level` — bit shift: 1, 2, 4, 8.
- **L144–145** `w = max(1, fullWidth/divisor)`, `h = …` — level size (e.g. 800×600, 400×300, 200×150, 100×75); `max(1, …)` guards tiny images.
- **L147–148** record sizes.
- **L150–154** `targetLevels[level] = downsampleRGB(targetReader, …)` — **precompute the target pyramid once.** Every future evaluation reuses it (saves 4 downsamples per call).
- **L156–160** `weightLevels[level] = downsampleScalar(weight, …)`.
- **L162–170** Sum all weights at this level into `totalWeightPerLevel[level]`.

## 3.4 `calculateFitness` — the heart

```java
// fitness/PyramidFitness.java  (lines 174-238)
174 |     @Override
175 |     public double calculateFitness(Individual individual) {
176 | 
177 |         BufferedImage candidateImage = renderer.renderProxy(individual);
178 | 
179 |         double[][][][] candidateLevels = scratchCandidateLevels.get();
180 | 
181 |         double totalError = 0.0;
182 | 
183 |         for (int level = minLevel; level < LEVELS; level++) {
184 | 
185 |             int w = levelWidths[level];
186 |             int h = levelHeights[level];
187 | 
188 |             double[][][] candidateLevel = candidateLevels[level];
189 | 
190 |             downsampleRGB(
191 |                     candidateImage,
192 |                     fullWidth, fullHeight,
193 |                     w, h,
194 |                     candidateLevel
195 |             );
196 | 
197 |             double[][][] targetLevel = targetLevels[level];
198 |             double[][] weightLevel = weightLevels[level];
199 | 
200 |             double levelError = 0.0;
201 | 
202 |             for (int y = 0; y < h; y++) {
203 |                 for (int x = 0; x < w; x++) {
204 | 
205 |                     double dr =
206 |                             targetLevel[y][x][0]
207 |                             - candidateLevel[y][x][0];
208 | 
209 |                     double dg =
210 |                             targetLevel[y][x][1]
211 |                             - candidateLevel[y][x][1];
212 | 
213 |                     double db =
214 |                             targetLevel[y][x][2]
215 |                             - candidateLevel[y][x][2];
216 | 
217 |                     double pixelError =
218 |                             LUMA_R * dr * dr
219 |                             + LUMA_G * dg * dg
220 |                             + LUMA_B * db * db;
221 | 
222 |                     levelError +=
223 |                             pixelError * weightLevel[y][x];
224 |                 }
225 |             }
226 | 
227 |             // Average per unit weight so levels with fewer
228 |             // pixels aren't automatically weighted lower.
229 |             totalError += levelError / totalWeightPerLevel[level];
230 |         }
231 | 
232 |         if (painterlyWeight > 0) {
233 |             totalError += painterlyWeight * PAINTERLY_MAX_PENALTY
234 |                     * painterlyPenalty(individual);
235 |         }
236 | 
237 |         return totalError;
238 |     }
```
- **L177** `candidateImage = renderer.renderProxy(individual)` — draw the candidate on this thread's scratch image.
- **L179** `candidateLevels = scratchCandidateLevels.get()` — this thread's buffers.
- **L181** `totalError = 0`.
- **L183** `for level = minLevel … 3` — **levels finer than `minLevel` are skipped entirely** (not even downsampled).
- **L185–186** level size; **L188** this level's candidate buffer.
- **L190–195** `downsampleRGB(candidateImage, …, candidateLevel)` — fill the buffer by box-averaging the candidate (the BufferedImage overload that **writes into** the supplied array — no allocation).
- **L197–198** Fetch the precomputed target and weights for this level.
- **L200** `levelError = 0`.
- **L202–225** For every pixel at this level:
  - **L205–215** `dr, dg, db` = target − candidate per channel.
  - **L217–220** `pixelError = 0.299·dr² + 0.587·dg² + 0.114·db²`.
  - **L222–223** `levelError += pixelError × weight` (ROI weighting).
- **L227–229** `totalError += levelError / totalWeightPerLevel[level]` — divide by the total weight → a **weighted mean** per level. Comment: "Average per unit weight so levels with fewer pixels aren't automatically weighted lower." Without this, level 0 (480,000 px) would outweigh level 3 (7,500 px) by 64× simply by pixel count.
- **L232–235** If `painterlyWeight > 0`, add `painterlyWeight × 0.05 × painterlyPenalty(individual)`.
- **L237** return.

**Range:** each `E_ℓ ∈ [0,1]`; so fitness ≤ 4 − minLevel's missing levels. Stage 0 (levels 2,3): ≤ 2; stage 1 (levels 1–3): ≤ 3; stage ≥ 2 (all four): ≤ 4. **This explains why fitness values jump at stage boundaries** and why the runner says they are "not comparable".

**Complexity per evaluation** (W×H = 480,000, S strokes):
- Render: O(S × stroke area) (anti-aliased fills).
- Downsampling: each included level reads **all** 480,000 source pixels (box-filter from the full image) → up to 4 × 480,000 ≈ **1.9 M `getRGB` calls**.
- Error loops: Σ level sizes ≈ 1.33 × 480,000 ≈ 640 k pixel operations.

## 3.5 The painterly penalty

```java
// fitness/PyramidFitness.java  (lines 240-280)
240 |     /**
241 |      * 0 for an individual that already matches the "painterly"
242 |      * reference (few, long, curved strokes); grows the further it
243 |      * is from that in stroke count, average length, and average
244 |      * curvature. Added to pixel error (scaled by painterlyWeight)
245 |      * rather than replacing it, so accuracy is nudged toward a
246 |      * painterly style rather than abandoned for one.
247 |      */
248 |     private double painterlyPenalty(Individual individual) {
249 | 
250 |         int strokeCount = individual.getStrokeCount();
251 | 
252 |         double totalLength = 0;
253 |         double totalAbsCurvature = 0;
254 | 
255 |         for (BrushStroke stroke : individual.getStrokes()) {
256 |             totalLength += stroke.getLength();
257 |             totalAbsCurvature += Math.abs(stroke.getCurvature());
258 |         }
259 | 
260 |         double avgLength =
261 |                 strokeCount > 0 ? totalLength / strokeCount : 0;
262 | 
263 |         double avgAbsCurvature =
264 |                 strokeCount > 0 ? totalAbsCurvature / strokeCount : 0;
265 | 
266 |         double countPenalty = clamp01(
267 |                 strokeCount / PAINTERLY_REFERENCE_STROKE_COUNT - 1);
268 | 
269 |         double lengthPenalty = clamp01(
270 |                 1 - avgLength / PAINTERLY_REFERENCE_LENGTH);
271 | 
272 |         double curvaturePenalty = clamp01(
273 |                 1 - avgAbsCurvature / PAINTERLY_REFERENCE_CURVATURE);
274 | 
275 |         return (countPenalty + lengthPenalty + curvaturePenalty) / 3.0;
276 |     }
277 | 
278 |     private static double clamp01(double value) {
279 |         return Math.max(0.0, Math.min(1.0, value));
280 |     }
```
- **L248–250** read stroke count.
- **L252–258** accumulate total length and total |curvature| across strokes.
- **L260–264** averages (guarding against division by zero when there are no strokes).
- **L266–267** `countPenalty = clamp01(strokeCount/60 − 1)` — **0 for ≤ 60 strokes, 1 for ≥ 120**. More strokes ⇒ less painterly.
- **L269–270** `lengthPenalty = clamp01(1 − avgLength/110)` — 0 for average length ≥ 110, 1 for length 0. Shorter ⇒ penalised.
- **L272–273** `curvaturePenalty = clamp01(1 − avgAbsCurvature/0.35)` — 0 once the average |curvature| reaches 0.35. Straighter ⇒ penalised. (Absolute value so both bow directions count.)
- **L275** average of the three → in [0, 1].
- **L278–280** `clamp01`.

**Why a penalty term?** It is a **penalty method** for soft preferences: "painterly" isn't a hard constraint; it's a trade-off the *user* sets with the slider while the GA optimises it. Accuracy is "nudged toward a painterly style rather than abandoned for one" (L243–246).

**Honest observation:** with the stage stroke counts (100–200) the count penalty is already ≈ 0.67–1 so it barely varies; the useful pressure comes from length and curvature. And in all logged experiments the slider was 0, so this term was **off**.

## 3.6 Helpers: uniform weights and the three downsamplers

```java
// fitness/PyramidFitness.java  (lines 282-347)
282 |     private static double[][] uniformWeight(int width, int height) {
283 | 
284 |         double[][] weight = new double[height][width];
285 | 
286 |         for (double[] row : weight) {
287 |             Arrays.fill(row, 1.0);
288 |         }
289 | 
290 |         return weight;
291 |     }
292 | 
293 |     private static double[][][] downsampleRGB(
294 |             PixelReader reader,
295 |             int srcWidth, int srcHeight,
296 |             int dstWidth, int dstHeight
297 |     ) {
298 | 
299 |         double[][][] out = new double[dstHeight][dstWidth][3];
300 | 
301 |         double scaleX = (double) srcWidth / dstWidth;
302 |         double scaleY = (double) srcHeight / dstHeight;
303 | 
304 |         for (int dy = 0; dy < dstHeight; dy++) {
305 | 
306 |             int y0 = (int) Math.floor(dy * scaleY);
307 | 
308 |             int y1 = Math.min(
309 |                     srcHeight,
310 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
311 |             );
312 | 
313 |             for (int dx = 0; dx < dstWidth; dx++) {
314 | 
315 |                 int x0 = (int) Math.floor(dx * scaleX);
316 | 
317 |                 int x1 = Math.min(
318 |                         srcWidth,
319 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
320 |                 );
321 | 
322 |                 double r = 0;
323 |                 double g = 0;
324 |                 double b = 0;
325 |                 int count = 0;
326 | 
327 |                 for (int y = y0; y < y1; y++) {
328 |                     for (int x = x0; x < x1; x++) {
329 | 
330 |                         Color c = reader.getColor(x, y);
331 | 
332 |                         r += c.getRed();
333 |                         g += c.getGreen();
334 |                         b += c.getBlue();
335 | 
336 |                         count++;
337 |                     }
338 |                 }
339 | 
340 |                 out[dy][dx][0] = r / count;
341 |                 out[dy][dx][1] = g / count;
342 |                 out[dy][dx][2] = b / count;
343 |             }
344 |         }
345 | 
346 |         return out;
347 |     }
```
- **L282–291 `uniformWeight`** — `new double[height][width]` then `Arrays.fill(row, 1.0)` per row.
- **L293–347 `downsampleRGB(PixelReader …)`** — builds the **target** pyramid level (JavaFX reader), allocating its output:
  - **L299** output `[dstHeight][dstWidth][3]`.
  - **L301–302** `scaleX = srcWidth/dstWidth` (a double: 1, 2, 4, 8 here).
  - **L304–311** for each destination row `dy`: the source row range `[y0, y1)`. `y0 = floor(dy × scaleY)`; `y1 = min(srcHeight, max(y0+1, floor((dy+1) × scaleY)))`. The `max(y0+1, …)` guarantees at least one source row; the `min(srcHeight, …)` stops overrun. For ÷2, destination row `dy` covers source rows `2dy` and `2dy+1`.
  - **L313–320** the same for columns.
  - **L322–338** sum `r,g,b` over the block and count pixels (`reader.getColor`).
  - **L340–342** **divide by count** → the block's **average** colour. This is a **box filter**: the simplest low-pass + decimation.

```java
// fitness/PyramidFitness.java  (lines 349-410)
349 |     /**
350 |      * Same downsampling as the PixelReader overload above (used
351 |      * for the target, precomputed once at construction), but
352 |      * reading from the Java2D candidate render instead. Both
353 |      * BufferedImage.getRGB and JavaFX's colours pack channels the
354 |      * same way (0-255 per channel), just accessed differently.
355 |      *
356 |      * Writes into the caller-provided (reused, per-thread) out
357 |      * array rather than allocating a new one every evaluation.
358 |      */
359 |     private static void downsampleRGB(
360 |             BufferedImage image,
361 |             int srcWidth, int srcHeight,
362 |             int dstWidth, int dstHeight,
363 |             double[][][] out
364 |     ) {
365 | 
366 |         double scaleX = (double) srcWidth / dstWidth;
367 |         double scaleY = (double) srcHeight / dstHeight;
368 | 
369 |         for (int dy = 0; dy < dstHeight; dy++) {
370 | 
371 |             int y0 = (int) Math.floor(dy * scaleY);
372 | 
373 |             int y1 = Math.min(
374 |                     srcHeight,
375 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
376 |             );
377 | 
378 |             for (int dx = 0; dx < dstWidth; dx++) {
379 | 
380 |                 int x0 = (int) Math.floor(dx * scaleX);
381 | 
382 |                 int x1 = Math.min(
383 |                         srcWidth,
384 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
385 |                 );
386 | 
387 |                 double r = 0;
388 |                 double g = 0;
389 |                 double b = 0;
390 |                 int count = 0;
391 | 
392 |                 for (int y = y0; y < y1; y++) {
393 |                     for (int x = x0; x < x1; x++) {
394 | 
395 |                         int argb = image.getRGB(x, y);
396 | 
397 |                         r += ((argb >> 16) & 0xFF) / 255.0;
398 |                         g += ((argb >> 8) & 0xFF) / 255.0;
399 |                         b += (argb & 0xFF) / 255.0;
400 | 
401 |                         count++;
402 |                     }
403 |                 }
404 | 
405 |                 out[dy][dx][0] = r / count;
406 |                 out[dy][dx][1] = g / count;
407 |                 out[dy][dx][2] = b / count;
408 |             }
409 |         }
410 |     }
```
- **L359–410 `downsampleRGB(BufferedImage … , double[][][] out)`** — identical algorithm but reads the **candidate** from a `BufferedImage`:
  - **L395** `argb = image.getRGB(x, y)` — packed 32-bit int `0xAARRGGBB`.
  - **L397–399** unpack with shifts and masks: `(argb >> 16) & 0xFF` = red, `(argb >> 8) & 0xFF` = green, `argb & 0xFF` = blue; `/255.0` → 0…1. (This avoids creating `Color` objects — fast.)
  - Result is written **into the caller-provided `out`** array, so no allocation.

```java
// fitness/PyramidFitness.java  (lines 412-457)
412 |     private static double[][] downsampleScalar(
413 |             double[][] src,
414 |             int srcWidth, int srcHeight,
415 |             int dstWidth, int dstHeight
416 |     ) {
417 | 
418 |         double[][] out = new double[dstHeight][dstWidth];
419 | 
420 |         double scaleX = (double) srcWidth / dstWidth;
421 |         double scaleY = (double) srcHeight / dstHeight;
422 | 
423 |         for (int dy = 0; dy < dstHeight; dy++) {
424 | 
425 |             int y0 = (int) Math.floor(dy * scaleY);
426 | 
427 |             int y1 = Math.min(
428 |                     srcHeight,
429 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
430 |             );
431 | 
432 |             for (int dx = 0; dx < dstWidth; dx++) {
433 | 
434 |                 int x0 = (int) Math.floor(dx * scaleX);
435 | 
436 |                 int x1 = Math.min(
437 |                         srcWidth,
438 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
439 |                 );
440 | 
441 |                 double sum = 0;
442 |                 int count = 0;
443 | 
444 |                 for (int y = y0; y < y1; y++) {
445 |                     for (int x = x0; x < x1; x++) {
446 |                         sum += src[y][x];
447 |                         count++;
448 |                     }
449 |                 }
450 | 
451 |                 out[dy][dx] = sum / count;
452 |             }
453 |         }
454 | 
455 |         return out;
456 |     }
457 | }
```
- **L412–456 `downsampleScalar`** — the same box-average for the ROI weight map `[y][x]` (one number per pixel, no channels).

## Likely questions on this file
- *Why sum levels rather than pick one?* Coarse levels give a smooth, large-scale signal; the fine level gives detail. The sum rewards both. It also smooths the fitness landscape (small misalignments hurt less at coarse levels).
- *Why divide by total weight?* So each level is a weighted *mean* in [0,1], and so ROI weights don't change the overall scale.
- *Why luma weights?* Perceptual importance of channels (BT.601).
- *Why precompute the target pyramid?* It never changes within a stage; computing it once saves ~4 downsamples per evaluation × 40 evaluations per generation.
- *Why skip levels early (`minLevel`)?* Speed, and the fine level is a weak signal when strokes are huge.
- *Is the fitness comparable across stages?* No — number of included levels, stroke counts and background differ.
- *Thread safety?* Shared state is read-only after construction; per-thread state sits in `ThreadLocal`s.
- *Weakness?* MSE in RGB isn't perceptually uniform; box filter isn't Gaussian; the pyramid re-reads the full image per level (a cascade would be cheaper).
