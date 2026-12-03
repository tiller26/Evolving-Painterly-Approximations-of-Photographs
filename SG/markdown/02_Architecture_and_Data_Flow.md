# 02 — Architecture and Data Flow

## 1. Package map (7 packages, 27 files)

| Package | Files | Responsibility |
|---|---|---|
| `src.model` | `Bristle`, `Brush`, `BrushStroke`, `Individual`, `Population`, `InitMode`, `StrokeFactory` | The **data being evolved** (genome + population) and how new genes are created |
| `src.image` | `TargetImageSampler` | **Analyses the target photo once**: colour lookup, Sobel edge-flow angles, mean colour |
| `src.rendering` | `BrushRenderer`, `CanvasRenderer`, `FastCanvasRenderer` | Turns a genome into **pixels** (detailed JavaFX path + fast Java2D path) |
| `src.fitness` | `FitnessFunction`, `PixelFitness`, `PyramidFitness` | **Scores** an individual against the target |
| `src.evolution` | `SelectionStrategy`, `CrossoverStrategy`, `MutationStrategy`, `TournamentSelection`, `OnePointCrossover`, `SpatialCrossover`, `RandomMutation`, `EvolutionEngine` | The **GA operators** and the generation loop |
| `src.app` | `Main`, `HeadlessRunner`, `EvolutionRunner` | **Entry points** and the stage-level **controller** |
| `src.ui` | `MainWindow`, `ControlPanel` | JavaFX **user interface** |
| `src.util` | `FitnessLogger` | CSV logging for convergence plots |

## 2. Dependency direction (who uses whom)

```
            Main / HeadlessRunner                    (entry points)
                     |
        +------------+-------------+
        v                          v
   MainWindow/ControlPanel     EvolutionRunner       (controller: stages, adaptation)
   (UI)                              |
                                     v
                              EvolutionEngine          (one-generation GA loop)
                    +----------------+------------------+----------------+
                    v                v                  v                v
           SelectionStrategy  CrossoverStrategy  MutationStrategy  FitnessFunction   <- interfaces
                    |                |                  |                |
           TournamentSelection SpatialCrossover   RandomMutation    PyramidFitness
                                OnePointCrossover        |                |
                                                         |                v
                                                         |         FastCanvasRenderer (Java2D)
                                                         v                |
                                                    StrokeFactory         |
                                                         |                |
                    +--------------------+---------------+----------------+
                    v                                                     v
        model: Population > Individual > BrushStroke > Brush > Bristle   TargetImageSampler
```

Rule of thumb: **arrows point downwards; `model` and `image` depend on nothing else in the project** (except that `model` uses `TargetImageSampler` for seeding). That is why you study `model` first.

## 3. The containment (data-structure) hierarchy

```
Population                      List<Individual>              (20 individuals)
 └─ Individual                  List<BrushStroke> + double fitness
     └─ BrushStroke             x, y, angle, length, curvature, Color, opacity, seed   ← the GENES
         └─ Brush (shared!)     List<Bristle> + bristleLength/Width/Spacing
             └─ Bristle         offsetX, offsetY, length, width, angle
```

* **One `Brush` object is shared by every stroke** (a reference, not a copy). It is *not* evolved — it is the "tool". Only the stroke parameters are evolved.
* `BrushStroke.copy()` is a **shallow-for-Brush, value-for-primitives** copy: JavaFX `Color` is immutable so sharing it is safe.

## 4. What happens in one generation (the most important flow)

```
EvolutionRunner.step()
  └─ stepGaGeneration()
       └─ EvolutionEngine.evolveOneGeneration()
            1. evaluatePopulation()                     ← parallelStream over 20 individuals
                   fitnessFunction.calculateFitness(ind)
                       FastCanvasRenderer.renderProxy(ind)   (draw strokes as thick curves onto a per-thread BufferedImage)
                       for level in minLevel..3: downsample candidate; weighted luma-MSE vs precomputed target level
                       sum levels (+ painterly penalty)
                   ind.setFitness(...)
            2. best = lowest fitness; bestCopy = deep copy
            3. newPopulation = [bestCopy]               ← ELITISM
            4. children = IntStream.range(0, 19).parallel().map(
                      p1 = tournament(3)   p2 = tournament(3)
                      child = spatialCrossover(p1,p2)
                      mutate(child) )
            5. population = newPopulation + children
            6. evaluatePopulation()                     ← score the new generation
  ← runner logs the best fitness (console + CSV)
  ← adaptMutationRates(best)                            ← escalate/decay mutation
  ← if generationInStage == 20: freeze best as background; beginStage(next)
```

## 5. What happens in one *stage*

```
beginStage(stage):
   - make CanvasRenderer (JavaFX, detailed) + FastCanvasRenderer (Java2D, proxy)
       background = mean colour of target, or the frozen background if one exists
   - make PyramidFitness(minLevel for this stage)
   - make Population(20 individuals × strokeCount(stage), lengths in [min,max](stage))
   - make TournamentSelection(3), SpatialCrossover, RandomMutation(current rates)
   - make EvolutionEngine(..., label="biased-stage7", generationOffset=stage*20)
   - previousGenerationFitness = null    (don't compare across the stage boundary)
... 20 generations ...
end of stage: frozenBackground = fullDetailRender(best)   → becomes the next stage's canvas
```

**Key point:** each stage is a *brand-new GA* (new population, new fitness object) whose canvas already contains all earlier stages' work. Only the *mutation rates* carry over between stages (they live in the runner).

## 6. Two renderers on purpose

| | `BrushRenderer` + `CanvasRenderer` | `FastCanvasRenderer` |
|---|---|---|
| Toolkit | JavaFX `Canvas` | Java2D `BufferedImage` |
| Detail | Every bristle (20 bristles × 80 segments = **1,600 line segments per stroke**) | One thick quadratic curve per stroke (**1 primitive per stroke**) |
| Used for | Showing the user; flattening a finished stage into the next background | Fitness evaluation |
| Thread | **JavaFX Application Thread only** (Canvas snapshot) | **Any thread** (parallel) |
| Reused buffers | New canvas each call | One `BufferedImage` per thread (`ThreadLocal`) |

The proxy approximates the whole brush by a single line whose width equals the brush footprint (`bristleWidth + bristleCount × spacing` = 2 + 20×1 = 22 px).

## 7. Threading model — one of the most "examinable" topics

| Thread | Does |
|---|---|
| **JavaFX Application Thread** | UI, `Platform.runLater` loop in `Main`, `EvolutionRunner.step()`, full-detail renders (`Canvas.snapshot` *must* be on this thread) |
| **ForkJoin common pool workers** (+ caller) | `parallelStream()` in `evaluatePopulation()` and the children-building `IntStream.range(...).parallel()` |

Safety arguments you should be able to give:
1. **Evaluation**: each task reads shared *read-only* data (target levels, background `BufferedImage`) and writes only (a) its own `Individual.fitness`, (b) its own thread's scratch buffers (`ThreadLocal`). No locks needed.
2. **Child creation**: each task reads the *old* population (not modified during the stream) and writes only to the *new child* it just created. `java.util.Random` is internally thread-safe (atomic CAS on the seed), so sharing it is *safe* — but it makes runs **non-deterministic** even though `SEED = 42` (the interleaving of calls to the shared RNG varies). That trade-off is explicitly documented in a comment.
3. **The logger** is `synchronized` so lines never interleave.
4. **Why Java2D for fitness?** JavaFX `Canvas`/`snapshot` requires the FX thread, which would serialise all evaluations. Java2D `BufferedImage` has no such restriction.

## 8. Why the controller is "stepped" (cooperative scheduling)

`EvolutionRunner.step()` performs **one generation** and returns. `Main.stepEvolution` then does:

```java
Platform.runLater(() -> stepEvolution(...));   // schedule the next step; return now
```

So the long optimisation is chopped into small tasks on the FX event queue; between tasks JavaFX can repaint and handle clicks. The alternative — a `while` loop on the FX thread — would freeze the window. (`HeadlessRunner` just loops, since there is no window to keep responsive.)

## 9. External resources and files

| Resource | Purpose |
|---|---|
| `file:C:/Users/matlo/Downloads/imaget.jpg` (hard-coded in `Main` and `HeadlessRunner`) | The target photo; resized to 800×600 |
| `fitness_log_init_comparison.csv` | Written by `Main` (columns `mode,generation,fitness`) — the convergence data for the biased/random experiment |
| `fitness_log_<label>.csv` | Written by `HeadlessRunner` |
| `output.png` | Written by `HeadlessRunner` |
| `pom.xml` | Maven build: Java 21, JavaFX controls 21.0.4, `javafx-maven-plugin` with main class `src.app.Main` |
| `hs_err_pid37204.log` | A JVM crash dump — "Out of Memory Error (os_windows.cpp)". This is the native OOM that the comments in `FastCanvasRenderer` and `PyramidFitness` refer to (thread-local buffer reuse was the fix). |
