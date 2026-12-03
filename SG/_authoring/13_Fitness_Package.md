# 13 — Walkthrough: the `fitness` package

**Role:** score an `Individual`. **Lower = better** (it is an *error*).
**Three files:** `FitnessFunction` (interface), `PixelFitness` (the first, simple version — unused now), `PyramidFitness` (the real one).

This is the **objective function** of the optimisation problem — the most examinable file after `EvolutionRunner`.

---

# 1. `FitnessFunction.java` (9 lines) — the contract

@@CODE fitness/FitnessFunction.java 1-10

- **L5** `public interface FitnessFunction` — an interface: a promise of behaviour with no implementation.
- **L7–9** One method: `double calculateFitness(Individual individual)`.

**Why an interface?** The **Strategy pattern**: `EvolutionEngine` only knows "something that scores an individual". You can swap `PixelFitness` ↔ `PyramidFitness` (or anything else) without editing the engine. That is how the project evolved from a simple metric to a pyramid metric without rewriting the GA.

---

# 2. `PixelFitness.java` (83 lines) — version 1: full-resolution squared error

@@CODE fitness/PixelFitness.java 1-28

- **L11** `implements FitnessFunction` — fulfils the contract.
- **L13–14** Needs the target sampler (to read the target) and a **JavaFX** `CanvasRenderer` (to draw the candidate).
- **L16–23** Constructor stores both.

@@CODE fitness/PixelFitness.java 30-83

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

@@CODE fitness/PyramidFitness.java 1-56

- **L14–29 Javadoc:** "Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution pixel error alone gives a weak signal about large-scale composition, so error is measured at coarser downsampled levels too and summed across levels. RGB channels are luma-weighted … An optional per-pixel ROI weight … further upweights regions the user cares about most." Also: it renders through `FastCanvasRenderer`, so it has "no JavaFX Application Thread dependency and calculateFitness() is safe to call concurrently".
- **L32** `LEVELS = 4` → scales ÷1, ÷2, ÷4, ÷8.
- **L34–36** Luma weights 0.299 / 0.587 / 0.114 (sum = 1, so a pixel's weighted error stays within [0, 1]).
- **L38–47** Reference values for a "very painterly" picture: **60 strokes**, **average length 110**, **average |curvature| 0.35**.
- **L49–55** `PAINTERLY_MAX_PENALTY = 0.05`: the most the penalty can add (at slider = 1), "a real nudge without being able to swamp accuracy".

> *Note on the comment at L41–44:* it is garbled — what it means is that each penalty component is **clamped to [0,1]**, so the penalty cannot grow without bound.

@@CODE fitness/PyramidFitness.java 57-97

- **L57** `FastCanvasRenderer renderer` — the Java2D renderer.
- **L59–60** full-resolution size; **L62** `minLevel` — first level included; **L72** `painterlyWeight` (0…1; from the UI slider).
- **L74–75** `levelWidths[]`, `levelHeights[]` — size of each level.
- **L77** `targetLevels[level][y][x][channel]` — the **pre-computed target at each level** (4-D array: level → row → column → R/G/B).
- **L78** `weightLevels[level][y][x]` — ROI weights per level.
- **L79** `totalWeightPerLevel[level]` — Σ weights per level (the denominator).
- **L81–97** `ThreadLocal<double[][][][]> scratchCandidateLevels` — each thread gets its own set of buffers for the candidate's pyramid. Javadoc: the full-res level alone is "~11 MB (800×600×3 doubles)"; reallocating that per individual per generation drove the native OOM crash. `ThreadLocal.withInitial` allocates them once per thread, on first use, sized from `levelHeights/levelWidths`.

## 3.3 Constructors — precomputation

@@CODE fitness/PyramidFitness.java 99-172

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

@@CODE fitness/PyramidFitness.java 174-238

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

@@CODE fitness/PyramidFitness.java 240-280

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

@@CODE fitness/PyramidFitness.java 282-347

- **L282–291 `uniformWeight`** — `new double[height][width]` then `Arrays.fill(row, 1.0)` per row.
- **L293–347 `downsampleRGB(PixelReader …)`** — builds the **target** pyramid level (JavaFX reader), allocating its output:
  - **L299** output `[dstHeight][dstWidth][3]`.
  - **L301–302** `scaleX = srcWidth/dstWidth` (a double: 1, 2, 4, 8 here).
  - **L304–311** for each destination row `dy`: the source row range `[y0, y1)`. `y0 = floor(dy × scaleY)`; `y1 = min(srcHeight, max(y0+1, floor((dy+1) × scaleY)))`. The `max(y0+1, …)` guarantees at least one source row; the `min(srcHeight, …)` stops overrun. For ÷2, destination row `dy` covers source rows `2dy` and `2dy+1`.
  - **L313–320** the same for columns.
  - **L322–338** sum `r,g,b` over the block and count pixels (`reader.getColor`).
  - **L340–342** **divide by count** → the block's **average** colour. This is a **box filter**: the simplest low-pass + decimation.

@@CODE fitness/PyramidFitness.java 349-410

- **L359–410 `downsampleRGB(BufferedImage … , double[][][] out)`** — identical algorithm but reads the **candidate** from a `BufferedImage`:
  - **L395** `argb = image.getRGB(x, y)` — packed 32-bit int `0xAARRGGBB`.
  - **L397–399** unpack with shifts and masks: `(argb >> 16) & 0xFF` = red, `(argb >> 8) & 0xFF` = green, `argb & 0xFF` = blue; `/255.0` → 0…1. (This avoids creating `Color` objects — fast.)
  - Result is written **into the caller-provided `out`** array, so no allocation.

@@CODE fitness/PyramidFitness.java 412-457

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
