# 91 — Glossary, Formulas and Parameters (one-stop reference)

## 1. Glossary

| Term | Meaning (in this project) |
|---|---|
| **Genetic Algorithm (GA)** | Population-based search using selection, crossover and mutation |
| **Metaheuristic** | General-purpose, derivative-free search strategy (GA, SA, PSO …) |
| **Genome / chromosome** | The encoded solution: an `Individual`'s ordered list of `BrushStroke`s |
| **Gene** | One parameter of a stroke (x, y, angle, length, curvature, colour, opacity, seed) |
| **Phenotype** | The rendered painting |
| **Fitness** | Score of an individual; here an *error* (lower = better) |
| **Population** | The 20 individuals evolved together |
| **Generation** | One loop: evaluate → select → crossover → mutate → replace |
| **Selection pressure** | How strongly better individuals are favoured as parents |
| **Tournament selection** | Choose k random individuals; the best of them is the parent |
| **Crossover (recombination)** | Combine two parents into a child |
| **Spatial crossover** | Cut the canvas with a random line; take each parent's strokes from one side |
| **Mutation** | Random perturbation of a child |
| **Gaussian mutation** | Add a normally distributed random number to a gene |
| **Structural mutation** | Add/delete/reorder strokes (changes genome shape) |
| **Elitism** | Copy the best individual unchanged into the next generation |
| **Exploration / exploitation** | Trying new regions vs refining good ones |
| **Premature convergence / stagnation** | Population stops improving (often in a local optimum) |
| **Adaptive parameter control** | Parameters change during the run based on feedback |
| **Local optimum** | A solution better than its neighbours but not the global best |
| **Fitness landscape** | The surface fitness defines over the search space |
| **Building-block hypothesis** | Good solutions are assembled from small good parts that crossover can combine |
| **Informed (heuristic) initialisation** | Starting individuals using domain knowledge |
| **Penalty method** | Adding a cost term for undesirable traits instead of forbidding them |
| **Coarse-to-fine** | Solve large features first, then refine details |
| **Frozen background** | Flattened best painting of a finished stage, used as the next stage's canvas |
| **Image pyramid** | The same image at successively halved resolutions |
| **Box filter** | Downsampling by averaging a block of pixels |
| **MSE** | Mean squared error |
| **Luma** | Perceptual brightness: 0.299R + 0.587G + 0.114B |
| **Sobel operator** | 3×3 gradient filters for edges |
| **Gradient** | Direction/size of fastest brightness change |
| **ROI** | Region of interest (user-painted mask weighting the error) |
| **Alpha / opacity** | Transparency of a stroke (0 transparent, 1 solid) |
| **Painter's algorithm** | Draw in order; later items cover earlier ones |
| **Quadratic Bézier** | Curve defined by start, control point, end |
| **Proxy render** | Cheap one-curve-per-stroke render used for fitness |
| **FX Application Thread** | The single JavaFX UI thread |
| **`ThreadLocal`** | Per-thread private copy of a variable |
| **Parallel stream** | Java stream processed by several threads |
| **Strategy pattern** | Interchangeable algorithms behind an interface |
| **Factory** | A method that creates objects (`StrokeFactory`) |
| **Embarrassingly parallel** | Independent tasks with no communication |

## 2. Formulas

**Position of a stroke's endpoints (proxy)**
```
θ = angle in radians
start = (x − cosθ·L/2, y − sinθ·L/2)      end = (x + cosθ·L/2, y + sinθ·L/2)
perp = (−sinθ, cosθ)                       control = (x, y) + perp · (curvature·L)
B(t) = (1−t)²·start + 2t(1−t)·control + t²·end      midpoint deviation = curvature·L / 2
```

**Brush footprint (proxy line width):** `bristleWidth + bristleCount·bristleSpacing = 2 + 20·1 = 22 px`

**Bristle placement (detailed render):** `offsetX_i = (i − count/2)·spacing`, tips `offsetY ~ N(0, 2²)`, length factor `0.75…1.25`, width factor `0.7…1.3`, angle `~ N(0, 4°²)`.
Per segment (80): `progress p = i/80`, `jitter = 0.8·sin(3πp + offsetX)`, `bend = 2p(1−p)·curvature·L`, `alpha = opacity·(1 − 0.35p)`, `segment width = bristleWidth·(0.8…1.2)`.

**Luma:** `Y = 0.299R + 0.587G + 0.114B`

**Sobel:** `Gx = (c−a) + 2(f−d) + (i−g)`, `Gy = (g−a) + 2(h−b) + (i−c)`; `gradient angle = atan2(Gy, Gx)`; **flow angle = gradient angle + 90°**.

**Pyramid fitness**
```
E_ℓ = Σ W_ℓ(p) · [0.299ΔR² + 0.587ΔG² + 0.114ΔB²]  /  Σ W_ℓ(p)         (level ℓ, box-filtered by 2^ℓ)
fitness = Σ_{ℓ=minLevel}^{3} E_ℓ  +  painterlyWeight · 0.05 · P
P = ( clamp01(n/60 − 1) + clamp01(1 − avgLen/110) + clamp01(1 − avg|κ|/0.35) ) / 3
```
Range: Σ over (4 − minLevel) levels, each ≤ 1.

**ROI weight:** `w = 1 + 4·alpha`, with `alpha = 1 − 0.85ⁿ` after n translucent dabs of alpha 0.15.

**Tournament probabilities (N, k, with replacement):** `P(best wins) = 1 − ((N−1)/N)^k`, `P(worst wins) = (1/N)^k`. For N = 20, k = 3: 14.3 % and 0.0125 %.

**Spatial crossover:** line normal `n = (cos φ, sin φ)`, φ ~ U[0, 2π); offset `o ~ U[min, max]` of corner projections; parent 1 contributes strokes with `p·n < o`, parent 2 those with `p·n ≥ o`.

**Adaptive control**
```
rel = (prev − cur)/prev
stagnating = rel < 0.002
rate  ← min(0.30, rate·1.4)  | max(0.10, rate·0.85)
srate ← min(0.25, srate·1.4) | max(0.15, srate·0.85)
σscale← min(1.4, σscale·1.4) | max(0.15, σscale·0.85)
```

**Stage schedule**
```
strokes(s)  = {100,150,200}[min(s,2)]
minLen(s)   = {80,40,15}[s]  (s<3)  else max(4,  15/1.4^(s−2))
maxLen(s)   = {220,120,60}[s](s<3)  else max(10, 60/1.4^(s−2))
minLevel(s) = {2,1,0}[min(s,2)]
global generation = 20·stage + generationInStage
```

## 3. All parameters in one table

| Parameter | Value | File : line |
|---|---|---|
| Canvas | 800 × 600 | `Main` 15–16, `HeadlessRunner` 33–34 |
| SEED | 42 | `EvolutionRunner` 52 |
| POPULATION_SIZE | 20 | `EvolutionRunner` 54 |
| GENERATIONS_PER_STAGE | 20 | `EvolutionRunner` 68 |
| STAGE_STROKE_COUNTS | 100, 150, 200 | `EvolutionRunner` 76 |
| STAGE_MIN_LENGTH / MAX_LENGTH | 80,40,15 / 220,120,60 | 77–78 |
| STAGE_LENGTH_SHRINK_FACTOR | 1.4 | 80 |
| MIN / MAX_STROKE_LENGTH_FLOOR | 4 / 10 | 81–82 |
| STAGE_MIN_PYRAMID_LEVEL | 2, 1, 0 | 94 |
| BASE rate / structural / σ-scale | 0.10 / 0.15 / 1.0 | 108–110 |
| MAX rate / structural / σ-scale | 0.3 / 0.25 / 1.4 | 124–126 |
| MIN σ-scale | 0.15 | 127 |
| GROWTH / DECAY factor | 1.4 / 0.85 | 128–129 |
| STAGNATION threshold | 0.002 | 140 |
| PERFECT_FITNESS_EPSILON | 1e-9 | 149 |
| Brush | 20, 45, 2, 1 | 225 |
| Tournament size | 3 | 275 |
| LEVELS | 4 | `PyramidFitness` 32 |
| Luma | 0.299 / 0.587 / 0.114 | `PyramidFitness` 34–36 |
| Painterly refs | 60 strokes / 110 length / 0.35 curvature | 45–47 |
| PAINTERLY_MAX_PENALTY | 0.05 | 55 |
| MIN_STROKE_COUNT | 20 | `RandomMutation` 17 |
| MAX_ABS_CURVATURE | 0.9 | 18 |
| Position σ / Angle σ / Length σ | 20 / 15 / 15 | 217–279 |
| Colour σ / Opacity σ / Curvature σ | 0.05 / 0.05 / 0.15 | 312–363 |
| Length clamp / Opacity clamp | 5–200 / 0–0.4 | 281–288 / 349 |
| Add-stroke length range | 20–120 | 174–175 |
| Initial curvature σ | 0.08 | `StrokeFactory` 22 |
| Initial angle noise / colour noise | 10° / 0.05 | `StrokeFactory` 57, 68–72 |
| Initial opacity | 0.05–0.25 | `StrokeFactory` 101–102 |
| ROI weight | 1 + 4·alpha | `MainWindow` 254 |
| ROI dab | alpha 0.15, radius 5–60 (default 25) | `MainWindow` 208, `ControlPanel` 29 |
| Bristle segments | 80 | `BrushRenderer` 151 |
