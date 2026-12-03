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

@@CODE app/EvolutionRunner.java 24-50

- **L24–29** "Orchestrates the evolution pipeline one small step at a time (one GA generation) so a caller on the JavaFX Application Thread can render a live preview between steps instead of blocking until completion."
- **L30–37** Layered coarse-to-fine GA stages: each stage evolves a small batch of strokes, then the stage's best is **flattened into a frozen background image** that the next stage paints on top of. Benefit: constant small search space. Cost: "unable to revisit an earlier stage's mistakes."
- **L38–47** **No budget**: stages continue indefinitely with finer strokes; the only stop is `PERFECT_FITNESS_EPSILON` — "in practice … effectively unreachable, so a run may simply continue until interrupted."
- **L48** Logs fitness per generation to CSV.

---

## 2. Constants (every number has a reason)

@@CODE app/EvolutionRunner.java 52-94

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

@@CODE app/EvolutionRunner.java 96-149

- **L96–106 comment:** once lengths bottom out "every further stage searches an identical parameter range, so fixed mutation rates/magnitudes tend to let the population settle and stop improving." Escalating **rate, structural rate and σ-scale together** when progress barely improves reintroduces variation; all three decay back once progress resumes. It runs **every generation**, not only per stage.
- **L108–110 baselines:** `BASE_MUTATION_RATE = 0.10`, `BASE_STRUCTURAL_MUTATION_RATE = 0.15`, `BASE_MUTATION_SIGMA_SCALE = 1.0`.
- **L112–123 comment (important design story):** ceilings were **lowered** from 0.6/0.6/2.0. With random-born strokes, an uncorrected stroke is costly, and structural "add stroke" injects one. "Regressing fitness kept reading as stagnation and pinning rates at the old, higher ceiling, which added chaos faster than mutation could correct it — a self-reinforcing spiral."
- **L124–129:** `MAX_MUTATION_RATE = 0.3`, `MAX_STRUCTURAL_MUTATION_RATE = 0.25`, `MAX_MUTATION_SIGMA_SCALE = 1.4`, `MIN_MUTATION_SIGMA_SCALE = 0.15`, `GROWTH_FACTOR = 1.4`, `DECAY_FACTOR = 0.85`.
- **L131–140 `STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002`** (0.2 %): "Much smaller than the 0.01 (1 %) this project used when escalation was judged per-stage … a single generation's improvement is naturally a fraction of a whole stage's."
- **L142–149 `PERFECT_FITNESS_EPSILON = 1e-9`:** zero is the exact match; the epsilon only tolerates floating-point noise, "not to accept a 'close enough' result."

> **Evidence from your CSV (computed for this study guide):** within a stage, the best fitness **never increased** (0 increases across ~29,865 generations) — direct proof that elitism works. And by the 0.2 % rule, the *biased* run counts as "stagnating" in ≈ 87–90 % of generations after generation ~60 (so its mutation rate sits at or near the 0.3 ceiling most of the time), while the *random* run stagnates in ≈ 42 % (it is still finding larger gains). A fair question to expect: *"so the controller is saturated?"* — yes, in the plateau regime it effectively runs at the high-variation settings, which is the intended "keep exploring when stuck" behaviour.

---

## 4. Fields

@@CODE app/EvolutionRunner.java 151-187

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

@@CODE app/EvolutionRunner.java 189-229

- **L189–206 Javadoc:** `roiWeight` from the brush UI; `painterlyWeight` 0..1 from the slider; `initMode`; `runLabel` ("biased"/"random") so **multiple runs can share one CSV** and be told apart; `logger` "owned and closed by the caller".
- **L217–223** store inputs.
- **L225** `brush = new Brush(20, 45, 2, 1, random)` — 20 bristles, length 45, width 2, spacing 1. Created **once** and shared by every stroke in every stage. Because it uses the seeded RNG first, **both runners (biased and random) get an identical brush**.
- **L226** logger.
- **L228** `beginStage(0)` — builds stage 0 immediately, so the runner is ready to `step()` right after construction.

---

## 6. `beginStage` — build a brand-new GA for a stage

@@CODE app/EvolutionRunner.java 231-306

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

@@CODE app/EvolutionRunner.java 308-358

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

@@CODE app/EvolutionRunner.java 360-379

- **L368–375 `step()`** — if in `GA_STAGE`, run one generation; return `true` if there's more to do (`phase != DONE`). The Javadoc: "Safe to call repeatedly from the JavaFX Application Thread … each call does a small, bounded amount of work." This is the **cooperative-scheduling hook** used by `Main`.
- **L377–379 `finish()`** — set `DONE`.

---

## 9. `stepGaGeneration` — one generation plus bookkeeping

@@CODE app/EvolutionRunner.java 381-436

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

@@CODE app/EvolutionRunner.java 438-501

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

@@CODE app/EvolutionRunner.java 503-531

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
