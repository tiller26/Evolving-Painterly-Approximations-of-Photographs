# 12 — Walkthrough: the `rendering` package

**Role:** convert a genome (`Individual`) into an image (the **phenotype**).
**Three classes, two paths:**

| Path | Classes | Used for |
|---|---|---|
| **Detailed** (JavaFX) | `BrushRenderer` + `CanvasRenderer` | What the user *sees*; flattening a finished stage into the next background |
| **Fast proxy** (Java2D) | `FastCanvasRenderer` | Fitness evaluation, in parallel |

**Theory you need:** painter's algorithm, alpha blending (`C = αS + (1−α)B`), quadratic Bézier curves, graphics-context state (save/restore), anti-aliasing, round line caps.

**Geometry vocabulary used throughout:**
- `mainAngle` = stroke angle in **radians** (`Math.toRadians`), because `sin`/`cos` use radians.
- **Direction vector** = `(cos θ, sin θ)` — along the stroke.
- **Perpendicular vector** = `(−sin θ, cos θ)` — rotate the direction by +90° — across the stroke.

---

# 1. `BrushRenderer.java` (228 lines)

## 1.1 `render` — full-detail stroke

@@CODE rendering/BrushRenderer.java 1-42

- **L3–8** Imports: `GraphicsContext` (JavaFX drawing API), `Color`, `StrokeLineCap`, and the model classes.
- **L14–19** Javadoc: "The bristle jitter RNG is seeded from the stroke's own seed gene, so the same genome always paints identically."
- **L20** `render(gc, stroke)` — paints **one stroke** onto the graphics context `gc`.
- **L22** Get the stroke's brush.
- **L24** `new Random(stroke.getSeed())` — a *fresh* RNG seeded by the gene. Same seed ⇒ same sequence of "random" widths ⇒ the same picture every time. This is how a stochastic-looking texture can still be a **deterministic function of the genome** (essential: fitness must be repeatable for the same genome; also lets the seed be an evolvable gene).
- **L26 `gc.save()`** pushes the current graphics state (line width, alpha, stroke colour, cap) on a stack; **L41 `gc.restore()`** pops it. This stops one stroke's settings leaking into the next.
- **L28** Round line caps — each little segment ends in a semicircle, so consecutive segments join smoothly with no gaps.
- **L29** Set the stroke colour once (same colour for all bristles).
- **L31–39** For every bristle, call `renderBristle`.

## 1.2 `renderProxy` — fast, single-curve stroke (JavaFX version)

@@CODE rendering/BrushRenderer.java 44-92

- **L44–52 Javadoc:** the whole brush is approximated by *one thick line* "instead of every individual bristle", used during fitness evaluation "where thousands of strokes are rendered per generation and per-bristle fidelity doesn't affect the fitness ranking enough to be worth its cost".
- **L57** `mainAngle` in radians.
- **L59** `halfLength = length / 2`.
- **L61–62** **Start point** = centre − direction × halfLength.
- **L64–65** **End point** = centre + direction × halfLength. (So the stroke is **centred** on (x, y).)
- **L67–68** The perpendicular unit vector.
- **L70** `bend = curvature × length` — how far the Bézier **control point** sits from the centre, in pixels.
- **L72–73** `control = centre + perpendicular × bend`.
- **L75–77** `footprintWidth = bristleWidth + bristleCount × bristleSpacing` = 2 + 20 × 1 = **22 px**: the width of the whole brush head, so one thick line covers what 20 bristles would.
- **L79** save state. **L81** round caps. **L82** colour. **L83** `setGlobalAlpha(opacity)` — **this is the alpha of the stroke** (the opacity gene). **L84** line width = footprint.
- **L86–89** `beginPath(); moveTo(start); quadraticCurveTo(control, end); stroke();` — draw one **quadratic Bézier** curve. When `curvature = 0` the control point is the centre, so the curve is a straight line.
- **L91** restore state.

> **Geometry check you can quote:** a quadratic Bézier's midpoint is `¼P0 + ½P1 + ¼P2`. With start and end symmetric about the centre, the midpoint deviates from the chord by **half** the control offset = `curvature × length / 2`.

## 1.3 `renderBristle` — one hair, as 80 little segments

@@CODE rendering/BrushRenderer.java 94-146

- **L94–97 Javadoc:** a bristle "travelling along the complete stroke path".
- **L105–106** `mainAngle` in radians.
- **L112–116** Perpendicular unit vector (across the brush).
- **L118–121** **Start X** = stroke.x + perp.x × `offsetX` + cos × `offsetY`. The bristle's `offsetX` shifts it **sideways** (that's the comb layout); its `offsetY` shifts it **along** the stroke (staggered tips).
- **L123–126** Same for Y with `sin`.
- **L132–134** `bristleLength = stroke.length × (bristle.length / 50)`. The bristle's own length (33.75–56.25 for nominal 45) divided by 50 → a factor ≈ 0.675…1.125. So bristles travel *different* distances ("Individual bristles don't all travel exactly the same distance").
- **L139–142** `angleVariation` = the bristle's small direction error (σ ≈ 4°) in radians.
- **L144–145** `finalAngle = mainAngle + angleVariation`.

@@CODE rendering/BrushRenderer.java 147-228

- **L151** `segments = 80` — the bristle is drawn as 80 short connected lines.
- **L153–154** Start the "pen" at the bristle's start.
- **L156** Loop `i = 1…80`.
- **L158–159** `progress = i/80` ∈ (0, 1]: how far along the stroke.
- **L165–168** `jitter = sin(progress × 3π + offsetX) × 0.8` — a gentle wobble (about 1.5 sine waves along the stroke, amplitude 0.8 px). Adding `offsetX` as a **phase** makes each bristle wobble differently (otherwise they'd all wobble in lockstep and look like a rigid sheet).
- **L179–181** `bend = 2 × progress × (1 − progress) × curvature × length` — the stroke's curvature. `2t(1−t)` is the Bézier **control-point weight** (the middle term of the quadratic Bézier). It is **0 at both ends and max (0.5) at the middle**, so the bristle bows smoothly. The Javadoc (L170–178) says it matches `renderProxy`'s curve. The bend depends only on the stroke, so **all bristles bow together**.
- **L183–188** `currentX = startX + cos(finalAngle) × bristleLength × progress + perp.x × (jitter + bend)`: move forward along the bristle's direction by the fraction completed, then offset sideways by wobble + bend.
- **L190–195** Same for Y.
- **L201–202** `paintStrength = 1 − progress × 0.35` → paint fades to 65 % by the end ("Paint becomes slightly weaker toward the end of the stroke") — like a real brush running out of paint.
- **L204–207** `setGlobalAlpha(opacity × paintStrength)`.
- **L212–214** `width = bristle.width × (0.8 + random.nextDouble() × 0.4)` — each segment's width varies 80–120 % (this is where the **seeded RNG** is consumed).
- **L216** set line width. **L218–223** `strokeLine(previous → current)`.
- **L225–226** the current point becomes the next segment's start.

**Cost:** 20 bristles × 80 segments = **1,600 `strokeLine` calls per stroke**; 100–200 strokes ⇒ up to 320,000 per preview. That is why this path is *never* used inside the fitness loop.

---

# 2. `CanvasRenderer.java` (128 lines) — whole-painting renderer (JavaFX)

@@CODE rendering/CanvasRenderer.java 1-57

- **L14–15** `width`, `height` — canvas size.
- **L17** `Color backgroundColor` — the starting colour.
- **L19–24** `Image backgroundImage` — **nullable**. When set, it replaces the flat colour: it is the *frozen result of earlier stages*.
- **L26** `BrushRenderer brushRenderer` — the delegate that draws individual strokes.
- **L28–33** Convenience constructor → white background (calls the main constructor via `this(...)`).
- **L35–53** Main constructor. The Javadoc explains the choice of background: using the target's **mean colour** (not white) "means transparent strokes start building on a base tone that's already approximately right".
- **L55–57** `setBackgroundImage` — called by `EvolutionRunner.beginStage` when moving to the next stage.

@@CODE rendering/CanvasRenderer.java 59-128

- **L62–64 `renderToImage`** → `render(individual, false)` — proxy strokes (legacy; used only by the old `PixelFitness`).
- **L71–73 `renderToImageFull`** → `render(individual, true)` — full bristle detail (display + freeze).
- **L75–119 `render`**:
  - **L81–82** Create an **off-screen** `Canvas` (not shown on screen).
  - **L84–85** Get its `GraphicsContext`.
  - **L87–92** Background: draw the frozen image if there is one, otherwise fill with the flat colour.
  - **L94–102** **Painter's algorithm**: loop over the strokes **in list order** and draw each; later strokes cover earlier ones. Branch on `fullDetail`.
  - **L107–111** Create a `WritableImage` of the same size (casting doubles to ints).
  - **L113–116 `canvas.snapshot(null, image)`** — render the canvas contents into the image. **This must run on the JavaFX Application Thread.** That constraint is the reason a second, Java2D renderer exists for parallel fitness.
  - **L118** return the image.
- **L121–127** getters.

---

# 3. `FastCanvasRenderer.java` (199 lines) — thread-safe proxy renderer (Java2D)

## 3.1 Why it exists

@@CODE rendering/FastCanvasRenderer.java 1-34

- **L3–8** Java2D (`java.awt`) imports: `BasicStroke`, `Graphics2D`, `RenderingHints`, `QuadCurve2D`, `BufferedImage`. **L10–11** JavaFX `Image`/`PixelReader` (used only to import a frozen background).
- **L17–27 Javadoc (key paragraph):** rendering onto a `BufferedImage` "has no dependency on the JavaFX Application Thread, so a whole population's fitness can be evaluated in parallel across CPU cores … instead of being serialized on the FX thread."
- **L30–31** `final int width/height`. **L33** `final Color backgroundColor` — `java.awt.Color` (not JavaFX).

@@CODE rendering/FastCanvasRenderer.java 35-72

- **L41** `BufferedImage backgroundImage` — nullable, a pixel copy of the frozen JavaFX background, "Copied once per stage, not per evaluation."
- **L43–55 Javadoc + L55** `ThreadLocal<BufferedImage> scratchImage`: **one scratch image per worker thread**, reused for every evaluation. The comment records the lesson: unbounded per-call allocation "drove a multi-hour run into a native out-of-memory crash (extreme GC churn, not a logic bug)".
- **L57–68** Constructor stores size, converts the JavaFX colour to AWT (`toAwtColor`), and creates the `ThreadLocal` with `ThreadLocal.withInitial(...)`: **the lambda runs lazily, the first time each thread calls `.get()`**, creating an 800×600 `TYPE_INT_RGB` image (4 bytes/pixel, no alpha channel — the canvas is always opaque).
- **L70–72** `setBackgroundImage` converts the frozen JavaFX image once.

## 3.2 `renderProxy(Individual)`

@@CODE rendering/FastCanvasRenderer.java 74-110

- **L74–85 Javadoc — thread-safety argument:** each thread touches only its own scratch image; all threads only *read* the shared `backgroundImage`; and the returned image is only valid until this thread's next call — callers must finish reading it first (`PyramidFitness.calculateFitness` does).
- **L88** `scratchImage.get()` — this thread's own image.
- **L90** `createGraphics()` — get a `Graphics2D` to draw into it.
- **L92–94** **Anti-aliasing ON** — smooth edges; matches the smooth look and avoids jagged "staircase" error.
- **L96–101** Reset the canvas: draw the frozen background (stretched to `width×height`) or fill with the flat mean colour. **This overwrites the previous individual's picture**, which is why reuse is safe.
- **L103–105** Draw each stroke **in order** (painter's algorithm).
- **L107** `g2.dispose()` — release native graphics resources (important to avoid leaks over millions of calls).
- **L109** return the scratch image.

## 3.3 `drawProxyStroke`

@@CODE rendering/FastCanvasRenderer.java 112-154

- **L114–129** The **same geometry** as `BrushRenderer.renderProxy`: start/end = centre ∓ direction × halfLength; control = centre + perpendicular × (curvature × length).
- **L131–135** Footprint width (22 px), cast to `float` as `BasicStroke` requires.
- **L137** `fxColor` — the stroke's JavaFX colour.
- **L139** `alpha = round(clamp01(opacity) × 255)` — AWT colours use an alpha of 0…255.
- **L141–145** `g2.setColor(new Color(r, g, b, alpha/255f))` — a colour *with* transparency, so `draw` blends with what is already there (source-over compositing).
- **L147–150** `BasicStroke(width, CAP_ROUND, JOIN_ROUND)`; `Math.max(footprintWidth, 0.1f)` guards against a zero/negative width.
- **L152–153** `g2.draw(new QuadCurve2D.Double(start, control, end))` — draw the Bézier outline with that thick pen.

## 3.4 Helpers

@@CODE rendering/FastCanvasRenderer.java 156-199

- **L156–179 `toBufferedImage`** — copy a JavaFX `Image` into a `BufferedImage` pixel by pixel via `getArgb(x,y)` → `setRGB(x,y,argb)`. The Javadoc: both use packed 32-bit ARGB, so "a direct copy with no colour-space work, and avoids pulling in the javafx.swing module just for this one conversion" (i.e. no `SwingFXUtils` dependency, keeping `pom.xml` to `javafx-controls`).
- **L181–186 `toAwtColor`** — JavaFX doubles (0…1) → AWT floats.
- **L188–190 `clamp01`** — clamp to [0, 1].
- **L192–198** getters.

---

## Comparison table (memorise)

| | `BrushRenderer.render` | `BrushRenderer.renderProxy` | `FastCanvasRenderer.drawProxyStroke` |
|---|---|---|---|
| Primitive | 20 bristles × 80 segments | 1 quadratic Bézier | 1 quadratic Bézier |
| API | JavaFX `GraphicsContext` | JavaFX `GraphicsContext` | Java2D `Graphics2D` |
| Thread | FX thread | FX thread | any thread |
| Anti-aliasing | JavaFX default | JavaFX default | explicitly ON |
| Used in the GA loop? | no (display + freeze) | legacy (`PixelFitness`) | **yes (every fitness call)** |

## Likely questions
- *Why two render paths?* Speed + thread-safety for fitness; fidelity for display.
- *Why does the seed gene exist?* Deterministic texture; evolvable texture.
- *What is `ThreadLocal`?* A variable with a separate copy per thread — so each worker gets its own scratch image without locks or sharing.
- *Does the proxy exactly match the final picture?* No — see `03_…` limitation #2: the proxy is centred on (x, y), while the detailed bristle render starts at (x, y) and runs forward about 0.68–1.13 × the stroke length. The proxy is an approximation used for ranking.
