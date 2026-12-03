# 16 — Walkthrough: `app/EvolutionRunner.java` (531 lines)

**Role:** the **controller / orchestrator** of the whole run. It sits *above* `EvolutionEngine`:

| Level | Class | Scope |
|---|---|---|
| Whole run | **`EvolutionRunner`** | stages, background freezing, mutation-rate adaptation, stopping rule, logging |
| One stage | `EvolutionEngine` | 20 generations of a GA on one population |
| One generation | `EvolutionEngine.evolveOneGeneration()` | select → crossover → mutate → evaluate |

This is the file where all the **strategy ideas** of the project meet: coarse-to-fine stages, frozen backgrounds, pyramid-level schedule, adaptive mutation, stepped execution.

---

## 1. Class Javadoc — read it as the project's summary

```java
// app/EvolutionRunner.java  (lines 24-50)
24 | /**
25 |  * Orchestrates the evolution pipeline one small step at a time
26 |  * (one GA generation) so a caller on the JavaFX Application
27 |  * Thread can render a live preview between steps instead of
28 |  * blocking until completion.
29 |  *
30 |  * Layered coarse-to-fine GA stages: each stage evolves a small
31 |  * batch of strokes (large strokes first, shrinking in later
32 |  * stages), then the stage's best individual is flattened into a
33 |  * frozen background image that the next stage paints on top of.
34 |  * This keeps each stage's search space small and constant
35 |  * regardless of how many total strokes have accumulated, at the
36 |  * cost of being unable to revisit an earlier stage's mistakes.
37 |  *
38 |  * There is no stroke, generation, stage, or time budget: after
39 |  * the initial ramp defined by STAGE_STROKE_COUNTS/STAGE_MIN_LENGTH/
40 |  * STAGE_MAX_LENGTH, more stages keep being added indefinitely
41 |  * (with progressively finer strokes). The only thing that stops
42 |  * the run is the best individual's fitness reaching
43 |  * PERFECT_FITNESS_EPSILON (an exact, or floating-point-exact,
44 |  * pixel match to the target). In practice, for a photographic
45 |  * target rendered with brush strokes, that is effectively
46 |  * unreachable, so a run may simply continue until interrupted.
47 |  *
48 |  * Logs fitness-per-generation to a CSV for convergence plots.
49 |  */
50 | public class EvolutionRunner {
```
- **L24–29** "Orchestrates the evolution pipeline one small step at a time (one GA generation) so a caller on the JavaFX Application Thread can render a live preview between steps instead of blocking until completion."
- **L30–37** Layered coarse-to-fine GA stages: each stage evolves a small batch of strokes, then the stage's best is **flattened into a frozen background image** that the next stage paints on top of. Benefit: constant small search space. Cost: "unable to revisit an earlier stage's mistakes."
- **L38–47** **No budget**: stages continue indefinitely with finer strokes; the only stop is `PERFECT_FITNESS_EPSILON` — "in practice … effectively unreachable, so a run may simply continue until interrupted."
- **L48** Logs fitness per generation to CSV.

---

## 2. Constants (every number has a reason)

```java
// app/EvolutionRunner.java  (lines 52-94)
52 |     private static final long SEED = 42L;
53 | 
54 |     private static final int POPULATION_SIZE = 20;
55 | 
56 |     /**
57 |      * Strokes are now born with a fully random angle/colour (see
58 |      * StrokeFactory) and only self-correct via mutation
59 |      * (mutateAngle/mutateColor re-anchor to the target), which
60 |      * touches a random subset of strokes per generation rather
61 |      * than fixing them all at once. 8 generations wasn't enough
62 |      * of a window for that correction to catch up before a stage
63 |      * freezes its strokes permanently, so fitness was regressing
64 |      * stage over stage instead of converging. Raised so freshly
65 |      * random-born strokes get more chances to snap toward the
66 |      * target before being locked in.
67 |      */
68 |     private static final int GENERATIONS_PER_STAGE = 20;
69 | 
70 |     // Coarse-to-fine: fewer, larger strokes first; more, smaller
71 |     // strokes in later stages. Stages beyond this array keep
72 |     // using the same stroke count while shrinking the stroke
73 |     // length further (see minLengthForStage/maxLengthForStage),
74 |     // so refinement can continue indefinitely instead of stopping
75 |     // at a fixed stroke budget.
76 |     private static final int[] STAGE_STROKE_COUNTS = { 100, 150, 200 };
77 |     private static final double[] STAGE_MIN_LENGTH = { 80, 40, 15 };
78 |     private static final double[] STAGE_MAX_LENGTH = { 220, 120, 60 };
79 | 
80 |     private static final double STAGE_LENGTH_SHRINK_FACTOR = 1.4;
81 |     private static final double MIN_STROKE_LENGTH_FLOOR = 4;
82 |     private static final double MAX_STROKE_LENGTH_FLOOR = 10;
83 | 
84 |     /**
85 |      * Minimum pyramid level (see PyramidFitness) compared during
86 |      * each of the initial ramp's stages: 0 = full resolution,
87 |      * higher = coarser-only. Comparing at full resolution is both
88 |      * the most expensive part of an evaluation and, while strokes
89 |      * are still coarse, the weakest signal about large-scale
90 |      * composition, so early stages skip it. Stages beyond the
91 |      * ramp reuse the last (finest, all-levels) entry, matching how
92 |      * the stroke-length schedule extrapolates.
93 |      */
94 |     private static final int[] STAGE_MIN_PYRAMID_LEVEL = { 2, 1, 0 };
```
| Line | Constant | Value | Meaning |
|---|---|---|---|
| L52 | `SEED` | 42 | RNG seed (for reproducible *intent*) |
| L54 | `POPULATION_SIZE` | 20 | individuals per stage |
| L68 | `GENERATIONS_PER_STAGE` | 20 | generations before freezing |
| L76 | `STAGE_STROKE_COUNTS` | {100, 150, 200} | strokes per individual in stages 0,1,2 (and every later stage = 200) |
| L77 | `STAGE_MIN_LENGTH` | {80, 40, 15} | shortest stroke at birth |
| L78 | `STAGE_MAX_LENGTH` | {220, 120, 60} | longest stroke at birth |
| L80 | `STAGE_LENGTH_SHRINK_FACTOR` | 1.4 | each stage after the ramp divides lengths by 1.4 |
| L81–82 | `MIN/MAX_STROKE_LENGTH_FLOOR` | 4 / 10 | lengths never shrink below this |
| L94 | `STAGE_MIN_PYRAMID_LEVEL` | {2, 1, 0} | first pyramid level compared |

- **L56–67 comment on `GENERATIONS_PER_STAGE`:** strokes self-correct only via mutation touching a random subset per generation; **8 generations wasn't enough** before a stage "freezes its strokes permanently", so fitness regressed stage over stage; raised to **20** so freshly born strokes get more chances to snap toward the target before being locked in. *(The comment's wording about "fully random" is slightly stale: the default is now target-informed.)*
- **L70–75:** coarse-to-fine; "Stages beyond this array keep using the same stroke count while shrinking the stroke length further."
- **L84–93:** the pyramid-level schedule and why: full resolution is "both the most expensive part of an evaluation and, while strokes are still coarse, the weakest signal about large-scale composition, so early stages skip it."

### The schedule you should be able to recite

| Stage | Strokes | Min length | Max length | Lowest pyramid level compared | Levels summed |
|---|---|---|---|---|---|
| 0 | 100 | 80 | 220 | 2 (÷4) | 2 (÷4, ÷8) |
| 1 | 150 | 40 | 120 | 1 (÷2) | 3 |
| 2 | 200 | 15 | 60 | 0 (full) | 4 |
| 3 | 200 | 10.7 | 42.9 | 0 | 4 |
| 4 | 200 | 7.7 | 30.6 | 0 | 4 |
| 5 | 200 | 5.5 | 21.9 | 0 | 4 |
| 6 | 200 | **4** (floor) | 15.6 | 0 | 4 |
| 7 | 200 | 4 | 11.2 | 0 | 4 |
| ≥ 8 | 200 | 4 | **10** (floor) | 0 | 4 |

From stage 8 onward every stage searches **exactly the same** parameter range — which is precisely why the adaptive mutation was added (next).

---

## 3. Adaptive-mutation constants

```java
// app/EvolutionRunner.java  (lines 96-149)
 96 |     // Adaptive mutation: once stroke length bottoms out at the
 97 |     // floors above, every further stage searches an identical
 98 |     // parameter range, so fixed mutation rates/magnitudes tend to
 99 |     // let the population settle and stop improving. Escalating
100 |     // rate, structural rate, and step-size sigma together when
101 |     // progress barely improves on the generation before reintroduces
102 |     // variation; all three decay back toward baseline once
103 |     // progress resumes, rather than staying permanently high.
104 |     // Adjusted every single generation (see adaptMutationRates)
105 |     // rather than only at stage boundaries, so a stall gets reacted
106 |     // to - and recovered from - within a stage instead of only
107 |     // after it ends.
108 |     private static final double BASE_MUTATION_RATE = 0.10;
109 |     private static final double BASE_STRUCTURAL_MUTATION_RATE = 0.15;
110 |     private static final double BASE_MUTATION_SIGMA_SCALE = 1.0;
111 | 
112 |     /*
113 |      * Lowered from the original 0.6/0.6/2.0 ceilings: with fully
114 |      * random birth angle/colour, an uncorrected stroke is much
115 |      * worse than it used to be, and structural mutation's "add a
116 |      * stroke" op (RandomMutation.mutateStructure) injects a fresh
117 |      * uncorrected one straight into the individual. Regressing
118 |      * fitness kept reading as stagnation and pinning rates at the
119 |      * old, higher ceiling, which added chaos faster than mutation
120 |      * could correct it - a self-reinforcing spiral. Lower ceilings
121 |      * still let stagnation-escape kick in, just without being able
122 |      * to flood the population with random strokes.
123 |      */
124 |     private static final double MAX_MUTATION_RATE = 0.3;
125 |     private static final double MAX_STRUCTURAL_MUTATION_RATE = 0.25;
126 |     private static final double MAX_MUTATION_SIGMA_SCALE = 1.4;
127 |     private static final double MIN_MUTATION_SIGMA_SCALE = 0.15;
128 |     private static final double MUTATION_RATE_GROWTH_FACTOR = 1.4;
129 |     private static final double MUTATION_RATE_DECAY_FACTOR = 0.85;
130 | 
131 |     /**
132 |      * Below this relative improvement, a single generation counts
133 |      * as "stagnating". Much smaller than the 0.01 (1%) this project
134 |      * used when escalation was judged per-stage (20 generations of
135 |      * accumulated improvement): a single generation's improvement
136 |      * is naturally a fraction of a whole stage's, so reusing 0.01
137 |      * here would read nearly every generation as stagnating and
138 |      * pin rates at their ceiling almost immediately.
139 |      */
140 |     private static final double STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002;
141 | 
142 |     /**
143 |      * Fitness (lower = better, see PyramidFitness) at or below
144 |      * which the best individual is considered a perfect match to
145 |      * the target. Zero is the mathematically exact match; a tiny
146 |      * positive epsilon is used instead purely to tolerate
147 |      * floating-point noise, not to accept a "close enough" result.
148 |      */
149 |     private static final double PERFECT_FITNESS_EPSILON = 1e-9;
```
- **L96–106 comment:** once lengths bottom out "every further stage searches an identical parameter range, so fixed mutation rates/magnitudes tend to let the population settle and stop improving." Escalating **rate, structural rate and σ-scale together** when progress barely improves reintroduces variation; all three decay back once progress resumes. It runs **every generation**, not only per stage.
- **L108–110 baselines:** `BASE_MUTATION_RATE = 0.10`, `BASE_STRUCTURAL_MUTATION_RATE = 0.15`, `BASE_MUTATION_SIGMA_SCALE = 1.0`.
- **L112–123 comment (important design story):** ceilings were **lowered** from 0.6/0.6/2.0. With random-born strokes, an uncorrected stroke is costly, and structural "add stroke" injects one. "Regressing fitness kept reading as stagnation and pinning rates at the old, higher ceiling, which added chaos faster than mutation could correct it — a self-reinforcing spiral."
- **L124–129:** `MAX_MUTATION_RATE = 0.3`, `MAX_STRUCTURAL_MUTATION_RATE = 0.25`, `MAX_MUTATION_SIGMA_SCALE = 1.4`, `MIN_MUTATION_SIGMA_SCALE = 0.15`, `GROWTH_FACTOR = 1.4`, `DECAY_FACTOR = 0.85`.
- **L131–140 `STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002`** (0.2 %): "Much smaller than the 0.01 (1 %) this project used when escalation was judged per-stage … a single generation's improvement is naturally a fraction of a whole stage's."
- **L142–149 `PERFECT_FITNESS_EPSILON = 1e-9`:** zero is the exact match; the epsilon only tolerates floating-point noise, "not to accept a 'close enough' result."

> **Evidence from your CSV (computed for this study guide):** within a stage, the best fitness **never increased** (0 increases across ~29,865 generations) — direct proof that elitism works. And by the 0.2 % rule, the *biased* run counts as "stagnating" in ≈ 87–90 % of generations after generation ~60 (so its mutation rate sits at or near the 0.3 ceiling most of the time), while the *random* run stagnates in ≈ 42 % (it is still finding larger gains). A fair question to expect: *"so the controller is saturated?"* — yes, in the plateau regime it effectively runs at the high-variation settings, which is the intended "keep exploring when stuck" behaviour.

---

## 4. Fields

```java
// app/EvolutionRunner.java  (lines 151-187)
151 |     private enum Phase { GA_STAGE, DONE }
152 | 
153 |     private final TargetImageSampler targetSampler;
154 |     private final double canvasWidth;
155 |     private final double canvasHeight;
156 |     private final double[][] roiWeight;
157 |     private final double painterlyWeight;
158 | 
159 |     private final Random random = new Random(SEED);
160 |     private final Brush brush;
161 |     private final FitnessLogger logger;
162 |     private final InitMode initMode;
163 |     private final String runLabel;
164 | 
165 |     private Phase phase = Phase.GA_STAGE;
166 | 
167 |     private int stageIndex;
168 |     private int generationInStage;
169 |     private EvolutionEngine currentEngine;
170 |     private CanvasRenderer currentStageRenderer;
171 |     private FastCanvasRenderer currentStageFastRenderer;
172 |     private Image frozenBackground;
173 | 
174 |     private double mutationRate = BASE_MUTATION_RATE;
175 |     private double structuralMutationRate = BASE_STRUCTURAL_MUTATION_RATE;
176 |     private double mutationSigmaScale = BASE_MUTATION_SIGMA_SCALE;
177 | 
178 |     /**
179 |      * Reset to null at the start of every stage (see beginStage),
180 |      * so a stage's first generation - whose fitness jumps due to
181 |      * the fresh batch of strokes just added, not real regression -
182 |      * is never compared against the previous stage's very different
183 |      * scale (stroke count/pyramid level can both change per stage).
184 |      */
185 |     private Double previousGenerationFitness;
186 | 
187 |     private RandomMutation currentMutation;
```
- **L151** `private enum Phase { GA_STAGE, DONE }` — a two-state machine (an enum declared inside the class).
- **L153–157** `final` inputs: `targetSampler`, canvas size, `roiWeight` (nullable), `painterlyWeight`.
- **L159** `Random random = new Random(SEED)` — **one RNG for the whole runner**, shared by the brush, populations, operators.
- **L160–163** `brush`, `logger`, `initMode`, `runLabel`.
- **L165** `phase = Phase.GA_STAGE`.
- **L167–172** state of the *current* stage: `stageIndex`, `generationInStage`, `currentEngine`, the two renderers, and **`frozenBackground`** (the accumulated painting so far; `null` until the first stage completes).
- **L174–176** the **current adaptive values** (start at the baselines). They live in the *runner*, so they **persist across stages**.
- **L178–185** `Double previousGenerationFitness` — the **boxed, nullable** type is deliberate: `null` = "no previous value". Reset to `null` at every stage start so a stage's first generation isn't compared with the previous stage's differently-scaled fitness.
- **L187** `currentMutation` — keep a reference so the adaptation code can call its setters.

---

## 5. Constructor

```java
// app/EvolutionRunner.java  (lines 189-229)
189 |     /**
190 |      * @param roiWeight nullable full-resolution [y][x] fitness
191 |      *        weight map from the interactive ROI brush.
192 |      * @param painterlyWeight 0..1; how much fitness rewards
193 |      *        "painterly" traits (fewer, longer, more curved
194 |      *        strokes) alongside pixel accuracy. See
195 |      *        PyramidFitness.
196 |      * @param initMode whether new strokes (initial population and
197 |      *        structural mutation's add-stroke op) are born
198 |      *        target-informed or fully random. See StrokeFactory.
199 |      * @param runLabel identifies this run (e.g. "biased",
200 |      *        "random") in console output and in the shared CSV's
201 |      *        mode column, so multiple runs can share one log file
202 |      *        and be told apart in a plot.
203 |      * @param logger CSV fitness logger, owned and closed by the
204 |      *        caller (may be shared across multiple EvolutionRunner
205 |      *        instances run side by side).
206 |      */
207 |     public EvolutionRunner(
208 |             TargetImageSampler targetSampler,
209 |             double canvasWidth,
210 |             double canvasHeight,
211 |             double[][] roiWeight,
212 |             double painterlyWeight,
213 |             InitMode initMode,
214 |             String runLabel,
215 |             FitnessLogger logger
216 |     ) {
217 |         this.targetSampler = targetSampler;
218 |         this.canvasWidth = canvasWidth;
219 |         this.canvasHeight = canvasHeight;
220 |         this.roiWeight = roiWeight;
221 |         this.painterlyWeight = painterlyWeight;
222 |         this.initMode = initMode;
223 |         this.runLabel = runLabel;
224 | 
225 |         this.brush = new Brush(20, 45, 2, 1, random);
226 |         this.logger = logger;
227 | 
228 |         beginStage(0);
229 |     }
```
- **L189–206 Javadoc:** `roiWeight` from the brush UI; `painterlyWeight` 0..1 from the slider; `initMode`; `runLabel` ("biased"/"random") so **multiple runs can share one CSV** and be told apart; `logger` "owned and closed by the caller".
- **L217–223** store inputs.
- **L225** `brush = new Brush(20, 45, 2, 1, random)` — 20 bristles, length 45, width 2, spacing 1. Created **once** and shared by every stroke in every stage. Because it uses the seeded RNG first, **both runners (biased and random) get an identical brush**.
- **L226** logger.
- **L228** `beginStage(0)` — builds stage 0 immediately, so the runner is ready to `step()` right after construction.

---

## 6. `beginStage` — build a brand-new GA for a stage

```java
// app/EvolutionRunner.java  (lines 231-306)
231 |     private void beginStage(int stage) {
232 | 
233 |         stageIndex = stage;
234 |         generationInStage = 0;
235 | 
236 |         currentStageRenderer = new CanvasRenderer(
237 |                 canvasWidth,
238 |                 canvasHeight,
239 |                 targetSampler.getMeanColor()
240 |         );
241 | 
242 |         currentStageFastRenderer = new FastCanvasRenderer(
243 |                 (int) canvasWidth,
244 |                 (int) canvasHeight,
245 |                 targetSampler.getMeanColor()
246 |         );
247 | 
248 |         if (frozenBackground != null) {
249 |             currentStageRenderer.setBackgroundImage(frozenBackground);
250 |             currentStageFastRenderer.setBackgroundImage(frozenBackground);
251 |         }
252 | 
253 |         FitnessFunction fitness = new PyramidFitness(
254 |                 targetSampler,
255 |                 currentStageFastRenderer,
256 |                 roiWeight,
257 |                 minPyramidLevelForStage(stage),
258 |                 painterlyWeight
259 |         );
260 | 
261 |         Population population = new Population(
262 |                 POPULATION_SIZE,
263 |                 brush,
264 |                 strokeCountForStage(stage),
265 |                 canvasWidth,
266 |                 canvasHeight,
267 |                 targetSampler,
268 |                 minLengthForStage(stage),
269 |                 maxLengthForStage(stage),
270 |                 random,
271 |                 initMode
272 |         );
273 | 
274 |         SelectionStrategy selection =
275 |                 new TournamentSelection(3, random);
276 | 
277 |         CrossoverStrategy crossover =
278 |                 new SpatialCrossover(canvasWidth, canvasHeight, random);
279 | 
280 |         currentMutation = new RandomMutation(
281 |                 mutationRate,
282 |                 structuralMutationRate,
283 |                 mutationSigmaScale,
284 |                 canvasWidth,
285 |                 canvasHeight,
286 |                 targetSampler,
287 |                 brush,
288 |                 random,
289 |                 initMode
290 |         );
291 | 
292 |         currentEngine = new EvolutionEngine(
293 |                 population,
294 |                 fitness,
295 |                 selection,
296 |                 crossover,
297 |                 currentMutation,
298 |                 logger,
299 |                 runLabel + "-stage" + stage,
300 |                 stage * GENERATIONS_PER_STAGE
301 |         );
302 | 
303 |         previousGenerationFitness = null;
304 | 
305 |         phase = Phase.GA_STAGE;
306 |     }
```
- **L233–234** record the stage number, reset `generationInStage`.
- **L236–240** new `CanvasRenderer` (JavaFX, detailed) with the **target's mean colour** as base.
- **L242–246** new `FastCanvasRenderer` (Java2D, proxy) with the same mean colour.
- **L248–251** if a **frozen background** exists, give it to *both* renderers → this stage paints on top of all earlier work.
- **L253–259** new `PyramidFitness(target, fastRenderer, roiWeight, minPyramidLevelForStage(stage), painterlyWeight)` — a **new fitness object per stage** because its precomputed target pyramid is shared but the *renderer/background* and `minLevel` differ.
- **L261–272** new random `Population` of `POPULATION_SIZE` individuals with `strokeCountForStage(stage)` strokes each and the stage's length range.
- **L274–275** `TournamentSelection(3, random)`.
- **L277–278** `SpatialCrossover(canvasWidth, canvasHeight, random)`.
- **L280–290** new `RandomMutation(...)` initialised with the **current** adaptive rates (so adaptation carries across stages).
- **L292–301** new `EvolutionEngine(population, fitness, selection, crossover, mutation, logger, runLabel + "-stage" + stage, stage × GENERATIONS_PER_STAGE)` — label like `biased-stage7`, generation offset `stage × 20` so numbering is continuous.
- **L303** `previousGenerationFitness = null`.
- **L305** `phase = GA_STAGE`.

> **Important concept:** each stage starts with a **fresh random population** (not the previous stage's survivors). Continuity comes from the *background image*, not from the genomes. The previous stage's strokes are frozen into pixels.

---

## 7. Stage-schedule helper methods

```java
// app/EvolutionRunner.java  (lines 308-358)
308 |     /**
309 |      * Stroke count for a given stage index. Stages beyond the
310 |      * tuned initial ramp reuse its last stroke count indefinitely
311 |      * (only stroke length keeps shrinking further).
312 |      */
313 |     private int strokeCountForStage(int stage) {
314 |         return STAGE_STROKE_COUNTS[Math.min(stage, STAGE_STROKE_COUNTS.length - 1)];
315 |     }
316 | 
317 |     /**
318 |      * Minimum stroke length for a given stage index, extrapolating
319 |      * past the tuned ramp by shrinking geometrically (with a
320 |      * floor) so refinement can keep going instead of stopping at a
321 |      * fixed stage count.
322 |      */
323 |     private double minLengthForStage(int stage) {
324 | 
325 |         if (stage < STAGE_MIN_LENGTH.length) {
326 |             return STAGE_MIN_LENGTH[stage];
327 |         }
328 | 
329 |         int extraStages = stage - STAGE_MIN_LENGTH.length + 1;
330 |         double shrunk = STAGE_MIN_LENGTH[STAGE_MIN_LENGTH.length - 1]
331 |                 / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);
332 | 
333 |         return Math.max(MIN_STROKE_LENGTH_FLOOR, shrunk);
334 |     }
335 | 
336 |     private double maxLengthForStage(int stage) {
337 | 
338 |         if (stage < STAGE_MAX_LENGTH.length) {
339 |             return STAGE_MAX_LENGTH[stage];
340 |         }
341 | 
342 |         int extraStages = stage - STAGE_MAX_LENGTH.length + 1;
343 |         double shrunk = STAGE_MAX_LENGTH[STAGE_MAX_LENGTH.length - 1]
344 |                 / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);
345 | 
346 |         return Math.max(MAX_STROKE_LENGTH_FLOOR, shrunk);
347 |     }
348 | 
349 |     /**
350 |      * Minimum (i.e. coarsest cutoff) pyramid level to include when
351 |      * scoring a stage. Stages beyond the tuned initial ramp reuse
352 |      * its last entry (0, full resolution), once strokes are fine
353 |      * enough that full-detail comparison is worth its cost.
354 |      */
355 |     private int minPyramidLevelForStage(int stage) {
356 |         return STAGE_MIN_PYRAMID_LEVEL[
357 |                 Math.min(stage, STAGE_MIN_PYRAMID_LEVEL.length - 1)];
358 |     }
```
- **L313–315 `strokeCountForStage`** — `STAGE_STROKE_COUNTS[min(stage, length−1)]` → stages 0,1,2 use 100,150,200; every later stage reuses 200. The `Math.min` is the "**clamp to last entry**" extrapolation.
- **L323–334 `minLengthForStage`**:
  - inside the table → use it;
  - beyond it: `extraStages = stage − 3 + 1`; `shrunk = lastValue / 1.4^extraStages` (**geometric decay**), then `max(floor, shrunk)`.
  - e.g. stage 3: 15/1.4 = 10.7; stage 4: 15/1.96 = 7.65; …; stage 6: 3.9 → floor **4**.
- **L336–347 `maxLengthForStage`** — same, from 60, floor **10**.
- **L355–358 `minPyramidLevelForStage`** — table with clamp-to-last: stage ≥ 2 → 0 (full resolution).

**Why geometric shrinkage?** Brush sizes in classical painterly rendering (Hertzmann) fall by a constant factor between layers (each layer's brush is a fixed fraction of the previous one); geometric decay also gives *diminishing* absolute change, matching diminishing remaining detail.

---

## 8. `step()` and the state machine

```java
// app/EvolutionRunner.java  (lines 360-379)
360 |     /**
361 |      * Advances the run by one GA generation. Safe to call
362 |      * repeatedly from the JavaFX Application Thread between
363 |      * renders; each call does a small, bounded amount of work.
364 |      *
365 |      * @return true if there is more work to do, false once a
366 |      *         perfect match has been found.
367 |      */
368 |     public boolean step() {
369 | 
370 |         if (phase == Phase.GA_STAGE) {
371 |             stepGaGeneration();
372 |         }
373 | 
374 |         return phase != Phase.DONE;
375 |     }
376 | 
377 |     private void finish() {
378 |         phase = Phase.DONE;
379 |     }
```
- **L368–375 `step()`** — if in `GA_STAGE`, run one generation; return `true` if there's more to do (`phase != DONE`). The Javadoc: "Safe to call repeatedly from the JavaFX Application Thread … each call does a small, bounded amount of work." This is the **cooperative-scheduling hook** used by `Main`.
- **L377–379 `finish()`** — set `DONE`.

---

## 9. `stepGaGeneration` — one generation plus bookkeeping

```java
// app/EvolutionRunner.java  (lines 381-436)
381 |     private void stepGaGeneration() {
382 | 
383 |         currentEngine.evolveOneGeneration();
384 |         generationInStage++;
385 | 
386 |         Individual best = currentEngine.getBestIndividual();
387 |         int globalGeneration = stageIndex * GENERATIONS_PER_STAGE + generationInStage;
388 | 
389 |         System.out.println(
390 |                 "[" + runLabel + "] Generation " + globalGeneration
391 |                 + " | Best fitness: " + best.getFitness());
392 | 
393 |         logger.log(runLabel + "-stage" + stageIndex, globalGeneration, best.getFitness());
394 | 
395 |         adaptMutationRates(best.getFitness());
396 |         previousGenerationFitness = best.getFitness();
397 | 
398 |         if (best.getFitness() <= PERFECT_FITNESS_EPSILON) {
399 | 
400 |             frozenBackground = currentStageRenderer.renderToImageFull(best);
401 | 
402 |             System.out.println(
403 |                     "[" + runLabel + "] Perfect match found at generation "
404 |                     + globalGeneration + "; stopping.");
405 | 
406 |             finish();
407 |             return;
408 |         }
409 | 
410 |         if (generationInStage >= GENERATIONS_PER_STAGE) {
411 | 
412 |             frozenBackground = currentStageRenderer.renderToImageFull(best);
413 | 
414 |             double stageFitness = best.getFitness();
415 | 
416 |             boolean pyramidLevelChanged =
417 |                     stageIndex > 0
418 |                     && minPyramidLevelForStage(stageIndex)
419 |                     != minPyramidLevelForStage(stageIndex - 1);
420 | 
421 |             System.out.println(
422 |                     "[" + runLabel + "] Stage " + stageIndex + " complete. Fitness="
423 |                     + stageFitness
424 |                     + (pyramidLevelChanged
425 |                             ? " (not comparable to the previous stage:"
426 |                             + " pyramid detail changed)" : "")
427 |                     + ". mutationRate=" + mutationRate
428 |                     + " structuralMutationRate=" + structuralMutationRate
429 |                     + " mutationSigmaScale=" + mutationSigmaScale
430 |                     + ". Starting stage " + (stageIndex + 1)
431 |                     + " (no stage limit; runs until a perfect match"
432 |                     + " is found).");
433 | 
434 |             beginStage(stageIndex + 1);
435 |         }
436 |     }
```
- **L383** `currentEngine.evolveOneGeneration()` — the actual GA step (see file 15).
- **L384** `generationInStage++`.
- **L386** `best = currentEngine.getBestIndividual()`.
- **L387** `globalGeneration = stageIndex × 20 + generationInStage`.
- **L389–391** console line: `[biased] Generation 123 | Best fitness: …`.
- **L393** CSV row (label e.g. `biased-stage6`).
- **L395** `adaptMutationRates(best.getFitness())` — escalate/decay (section 10).
- **L396** remember this generation's fitness for next time.
- **L398–408 — perfect-match stop:** if `best ≤ 1e-9` → freeze (`renderToImageFull(best)`) so `getFinalImage()` has the result, print a message, `finish()`, return.
- **L410–435 — end of stage:** if `generationInStage ≥ 20`:
  - **L412** `frozenBackground = currentStageRenderer.renderToImageFull(best)` — **freeze**: render the best individual in **full bristle detail** onto the stage's canvas and keep the image as the next background. (Runs on the FX thread because of `Canvas.snapshot`.)
  - **L416–419** `pyramidLevelChanged` — true if this stage's min-level differs from the previous stage's (stages 1 and 2).
  - **L421–432** print a stage summary, adding a warning when fitness isn't comparable.
  - **L434** `beginStage(stageIndex + 1)` — start the next stage.

**Order matters:** adaptation happens *before* the stage-end check, and `beginStage` creates a new `RandomMutation` with the *just-adapted* rates.

---

## 10. `adaptMutationRates` — the feedback controller

```java
// app/EvolutionRunner.java  (lines 438-501)
438 |     /**
439 |      * Escalates mutation rate, structural rate, and step-size sigma
440 |      * when the current generation barely improved on the one
441 |      * before it (stagnation) - reintroducing both more frequent and
442 |      * bigger mutations to escape a local optimum. When real
443 |      * progress resumes, rate and structural rate decay back toward
444 |      * their baseline, while sigma keeps shrinking below baseline
445 |      * for ever-finer creep, the way it would with no stagnation at
446 |      * all. Runs after every generation (not just at stage
447 |      * boundaries) so a stall is reacted to - and recovered from -
448 |      * within a stage, not only once it ends.
449 |      *
450 |      * previousGenerationFitness is reset to null at the start of
451 |      * every stage (see beginStage), so this never compares a
452 |      * stage's first generation - whose fitness jumps because a
453 |      * fresh batch of strokes was just added, not real regression -
454 |      * against the previous stage's different scale (stroke
455 |      * count/pyramid level can both change per stage).
456 |      */
457 |     private void adaptMutationRates(double currentFitness) {
458 | 
459 |         if (previousGenerationFitness == null) {
460 |             return;
461 |         }
462 | 
463 |         double relativeImprovement =
464 |                 previousGenerationFitness > 0
465 |                 ? (previousGenerationFitness - currentFitness) / previousGenerationFitness
466 |                 : 0;
467 | 
468 |         boolean stagnating =
469 |                 relativeImprovement < STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD;
470 | 
471 |         if (stagnating) {
472 | 
473 |             mutationRate = Math.min(
474 |                     MAX_MUTATION_RATE, mutationRate * MUTATION_RATE_GROWTH_FACTOR);
475 | 
476 |             structuralMutationRate = Math.min(
477 |                     MAX_STRUCTURAL_MUTATION_RATE,
478 |                     structuralMutationRate * MUTATION_RATE_GROWTH_FACTOR);
479 | 
480 |             mutationSigmaScale = Math.min(
481 |                     MAX_MUTATION_SIGMA_SCALE,
482 |                     mutationSigmaScale * MUTATION_RATE_GROWTH_FACTOR);
483 | 
484 |         } else {
485 | 
486 |             mutationRate = Math.max(
487 |                     BASE_MUTATION_RATE, mutationRate * MUTATION_RATE_DECAY_FACTOR);
488 | 
489 |             structuralMutationRate = Math.max(
490 |                     BASE_STRUCTURAL_MUTATION_RATE,
491 |                     structuralMutationRate * MUTATION_RATE_DECAY_FACTOR);
492 | 
493 |             mutationSigmaScale = Math.max(
494 |                     MIN_MUTATION_SIGMA_SCALE,
495 |                     mutationSigmaScale * MUTATION_RATE_DECAY_FACTOR);
496 |         }
497 | 
498 |         currentMutation.setMutationRate(mutationRate);
499 |         currentMutation.setStructuralMutationRate(structuralMutationRate);
500 |         currentMutation.setMutationSigmaScale(mutationSigmaScale);
501 |     }
```
- **L457–461** if `previousGenerationFitness == null` (first generation of a stage) → return: no baseline to compare with.
- **L463–466** `relativeImprovement = (previous − current)/previous` (guarding `previous > 0` against division by zero). Because of elitism this is ≥ 0 within a stage; it is the **fractional improvement** of the best individual this generation.
- **L468–469** `stagnating = relativeImprovement < 0.002`.
- **L471–482 stagnating branch:** multiply each of the three by **1.4**, **capped** with `Math.min(MAX, …)`:
  - `mutationRate`: 0.10 → 0.14 → 0.196 → 0.274 → **0.3** (cap).
  - `structuralMutationRate`: 0.15 → 0.21 → **0.25**.
  - `mutationSigmaScale`: 1.0 → **1.4**.
- **L484–496 improving branch:** multiply by **0.85**, **floored** with `Math.max`:
  - rate and structural rate decay back **to their baselines** (0.10, 0.15), never below.
  - σ-scale decays **below** its baseline of 1.0, down to **0.15** (≈ 12 improving generations to go from 1.0 to the floor) → ever-finer creep.
- **L498–500** push the three values into the live `RandomMutation` via its setters.

**Why asymmetric bounds?** Rates are floored at baseline (there should always be *some* variation); σ is allowed to fall far below baseline (fine polishing when progress is steady) — a deliberate choice, explained in the Javadoc (L440–446).

**Theory link:** this is **adaptive parameter control** (feedback from the search changes parameters), conceptually like Rechenberg's 1/5 rule for step size, but driven by *relative improvement* instead of a success rate.

---

## 11. Accessors for the UI

```java
// app/EvolutionRunner.java  (lines 503-531)
503 |     public boolean isDone() {
504 |         return phase == Phase.DONE;
505 |     }
506 | 
507 |     /**
508 |      * The current best individual's fitness (lower = better), for
509 |      * a live numeric readout alongside the preview image.
510 |      */
511 |     public double getBestFitness() {
512 |         return currentEngine.getBestIndividual().getFitness();
513 |     }
514 | 
515 |     /**
516 |      * The current best-so-far, rendered in full bristle detail.
517 |      */
518 |     public Image getPreviewImage() {
519 |         return currentStageRenderer.renderToImageFull(
520 |                 currentEngine.getBestIndividual());
521 |     }
522 | 
523 |     /**
524 |      * The finished result. Only meaningful once {@link #isDone()}
525 |      * is true, but is also the correct "final" image to show as
526 |      * soon as the most recent stage completes.
527 |      */
528 |     public Image getFinalImage() {
529 |         return frozenBackground;
530 |     }
531 | }
```
- **L503–505 `isDone()`**.
- **L511–513 `getBestFitness()`** — for the live number next to the preview.
- **L518–521 `getPreviewImage()`** — renders the **current best** in full bristle detail on top of the stage's background. This is what the user sees each step (an FX-thread render of up to 200 strokes × 1,600 segments).
- **L528–530 `getFinalImage()`** — returns `frozenBackground` (the last completed stage's flattened painting).

---

## 12. Mental model to carry into the presentation

```
runner.step() ─┐
               ├─ engine.evolveOneGeneration()   (GA step)
               ├─ log
               ├─ adaptMutationRates()           (feedback)
               ├─ if perfect  → freeze, DONE
               └─ if 20 gens  → freeze(best, full detail) → beginStage(next): new population, new fitness, background = frozen image
```

## Likely questions
- *Why stages instead of one big GA?* Constant small search space, cheaper evaluations, mimics human block-in/refine workflow, matches Hertzmann's coarse-to-fine layers. Downside: greedy.
- *Why does the fitness jump at a stage boundary?* Number of pyramid levels summed changes in stages 0→1→2, a fresh batch of random strokes is painted on top, and the proxy-vs-full render mismatch of the frozen background.
- *What carries over between stages?* The frozen image and the adaptive mutation parameters. Not the population.
- *Why does the runner not use `engine.evolve()`?* To return control to the UI every generation.
- *What stops the run?* Only a perfect match (practically unreachable) — otherwise user interruption (or the generation cap in `HeadlessRunner`).
- *Why a boxed `Double`?* So `null` can mean "unset".
- *Why share one `Random`?* Simplicity and reproducible intent — but see non-determinism under parallel streams.
- *Why 20 / 100 / 150 / 200 / 3?* They are tuned constants (comment history shows `GENERATIONS_PER_STAGE` was raised from 8 → 20 after observing regression). Don't claim they are optimal; say they were chosen empirically and are the first thing to tune with a parameter sweep.
