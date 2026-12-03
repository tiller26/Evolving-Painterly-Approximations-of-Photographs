# 00 — START HERE: Systematic Learning Roadmap

**Project:** Evolutionary Art — a Genetic Algorithm (GA) that "paints" a target photo using brush strokes.
**Stack:** Java 21, JavaFX 21 (UI + image I/O), Java2D (fast headless rendering), Maven.
**Size:** 27 source files, ~4,000 lines, 7 packages.

This pack is organised so that you can learn the project **bottom-up** (small pieces first, then the pieces that use them) and then rehearse presenting it.

---

## How the pack is organised

| File | What it gives you |
|---|---|
| `00_Learning_Roadmap` | This file: the order to study in, with time estimates and self-tests |
| `01_Project_Idea_and_Theory` | The *why*: the optimisation problem, GA theory, and every theory idea the code relies on |
| `02_Architecture_and_Data_Flow` | The big picture: packages, class diagram, what happens in one generation, threading |
| `03_Algorithm_and_Data_Structure_Choices` | Every design choice, the alternatives, and the justification — your "why did you do it that way?" answers |
| `10`–`19` walkthroughs | **Line-by-line** explanation of every source file (real code, with real line numbers) |
| `90_Q_and_A_Bank` | Likely examiner questions with model answers, including honest weaknesses |
| `91_Glossary_Formulas_Parameters` | One-page reference: all formulas, all constants, all jargon |

Each topic exists as a **PDF** (in `pdf/`) and as a **Markdown copy** (in `markdown/`). `ALL_COMPLETE_STUDY_GUIDE` contains everything in one file.

> **How to read the walkthroughs.** Each one shows a block of the real source (with its real line numbers), then explains it line by line, then adds "Why this way?" notes. When you present, you can open the source and say "line 54 does X because Y".

---

## The study order (and why)

The order follows the **dependency direction** of the code: you must understand a class before the classes that use it. It is also the order in which the *idea* builds up.

### Phase 0 — Concepts first (≈ 2 hours)
Do not open the code yet.
1. Read `01_Project_Idea_and_Theory` end to end.
2. Read `02_Architecture_and_Data_Flow` — just the diagrams and the "one generation" section.
3. Skim `91_Glossary_Formulas_Parameters`.

**Self-test (say out loud, no notes):**
- What is the *genome*? What is the *phenotype*? What is the *fitness*, and is lower or higher better here?
- Name the 4 GA operators used here and where each lives.
- Why is the run split into *stages*?

### Phase 1 — The data model: what is being evolved (≈ 1.5 hours)
Read `10_Model_Package` (Bristle → Brush → BrushStroke → Individual → Population → InitMode → StrokeFactory).
**Goal:** be able to draw the containment hierarchy `Population ⊃ Individual ⊃ BrushStroke ⊃ Brush ⊃ Bristle` from memory and say which fields are *genes*.

**Self-test:** Which 9 fields make up a BrushStroke? Which of them are mutable and which are shared? Why does `copy()` not copy the Brush?

### Phase 2 — Looking at the target image (≈ 1 hour)
Read `11_Image_TargetImageSampler`.
**Goal:** explain the Sobel operator, why a stroke should run *perpendicular to the gradient*, and what the mean colour is used for.

### Phase 3 — Turning a genome into pixels (≈ 1.5 hours)
Read `12_Rendering_Package` (BrushRenderer, CanvasRenderer, FastCanvasRenderer).
**Goal:** explain the *two* render paths (full bristle detail vs fast proxy), why there are two, and why FastCanvasRenderer uses `ThreadLocal`.

### Phase 4 — Measuring quality (≈ 2 hours)  ← most examinable
Read `13_Fitness_Package` (FitnessFunction, PixelFitness, PyramidFitness).
**Goal:** write the pyramid fitness formula from memory; explain luma weights, ROI weights, the painterly penalty, and why `minLevel` exists.

### Phase 5 — The GA operators (≈ 2 hours)  ← most examinable
Read `14_Evolution_Operators` (the three interfaces, TournamentSelection, SpatialCrossover, OnePointCrossover, RandomMutation).
**Goal:** explain selection pressure with numbers, why spatial crossover beats index crossover here, and all 7 + 3 mutation operators.

### Phase 6 — The GA loop (≈ 1 hour)
Read `15_EvolutionEngine`.
**Goal:** trace `evolveOneGeneration()` line by line; explain elitism and both parallel streams.

### Phase 7 — The controller (≈ 2 hours)  ← most examinable
Read `16_EvolutionRunner`.
**Goal:** explain stages, the coarse-to-fine schedule, frozen backgrounds, adaptive mutation, and why `step()` does one generation at a time.

### Phase 8 — The entry points and UI (≈ 1.5 hours)
Read `17_App_Main_and_HeadlessRunner`, then `18_UI_and_Util`, then `19_Build_pom`.
**Goal:** explain the biased-vs-random live experiment, JavaFX threading (`Platform.runLater`), and the ROI mask.

### Phase 9 — Choices, then rehearsal (≈ 3 hours)
1. Read `03_Algorithm_and_Data_Structure_Choices` — now that you know the code, the justifications will land.
2. Work through `90_Q_and_A_Bank` — cover the answer, say yours, compare.
3. Do the **trace drill** below.

**Total: ≈ 16 hours**, comfortably done in 4 evenings.

---

## Suggested 4-evening schedule

| Evening | Do | Finish by being able to… |
|---|---|---|
| 1 | Phase 0 + Phase 1 + Phase 2 | Explain the problem and the data model without notes |
| 2 | Phase 3 + Phase 4 | Explain how a candidate is drawn and scored |
| 3 | Phase 5 + Phase 6 + Phase 7 | Explain a full generation and a full stage |
| 4 | Phase 8 + Phase 9 | Give the 5-minute pitch and answer 15 questions cold |

---

## The trace drill (do this the night before)

Close everything. On a blank page, trace **one generation** from memory:

1. `EvolutionRunner.step()` → `stepGaGeneration()`
2. `EvolutionEngine.evolveOneGeneration()`
3. `evaluatePopulation()` → `PyramidFitness.calculateFitness()` → `FastCanvasRenderer.renderProxy()` → downsample → pyramid error
4. elitism copy → 19 × (select, select, crossover, mutate) → new population → evaluate again
5. back in the runner: log, `adaptMutationRates`, check perfect match, check stage end → freeze background → `beginStage(next)`

If you can do that with the class and method names, you know the project.

---

## The 60-second pitch (memorise)

> "My project evolves a painting. The genome is a list of brush strokes — position, angle, length, curvature, colour, opacity and a texture seed. A genetic algorithm with tournament selection, spatial crossover, seven kinds of Gaussian parametric mutation plus structural mutation, and elitism, minimises a multi-resolution pyramid error against a target photo. To keep the search tractable it works coarse-to-fine in stages: large strokes first, then the best result is frozen into a background and smaller strokes are evolved on top. I also made the initialisation *target-informed* — strokes are born along the image's edge direction and with the local colour using a Sobel filter — and I ran a live A/B experiment against fully random initialisation: the informed version converges to roughly 0.065 error versus roughly 0.155 for random. Fitness evaluation is parallelised across cores using a Java2D renderer with per-thread scratch buffers."

## The 5-minute structure

1. **Problem** (30 s): approximate an image with a limited vocabulary of strokes — a black-box optimisation problem with a huge, rugged, mixed continuous/structural search space.
2. **Representation** (45 s): variable-length list of strokes; order matters (painter's algorithm).
3. **Fitness** (60 s): pyramid MSE, luma-weighted, ROI-weighted, optional painterly penalty.
4. **Operators** (60 s): tournament k=3, spatial crossover, mutation menu, elitism.
5. **Control strategy** (60 s): coarse-to-fine stages, frozen backgrounds, adaptive mutation on stagnation.
6. **Evidence & engineering** (45 s): biased vs random result; parallelism; the out-of-memory lesson that led to `ThreadLocal` scratch buffers.

---

## A note on honesty in this pack

The "why" behind some choices is written in the code comments (e.g. why `GENERATIONS_PER_STAGE` was raised, why mutation-rate ceilings were lowered). Where a justification comes from a comment, the walkthrough says so. Where I am explaining *theory that supports a choice* (rather than quoting your own stated reason), it is marked **"Theory support"**. In `90_Q_and_A_Bank` and `03_...` there is a section of **known limitations** — examiners respect a candidate who already knows the weak spots of their own work, so learn those too.
