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

```java
// rendering/BrushRenderer.java  (lines 1-42)
 1 | package src.rendering;
 2 | 
 3 | import javafx.scene.canvas.GraphicsContext;
 4 | import javafx.scene.paint.Color;
 5 | import javafx.scene.shape.StrokeLineCap;
 6 | import src.model.Bristle;
 7 | import src.model.Brush;
 8 | import src.model.BrushStroke;
 9 | 
10 | import java.util.Random;
11 | 
12 | public class BrushRenderer {
13 | 
14 |     /**
15 |      * Renders a brush stroke onto the canvas.
16 |      *
17 |      * The bristle jitter RNG is seeded from the stroke's own
18 |      * seed gene, so the same genome always paints identically.
19 |      */
20 |     public void render(GraphicsContext gc, BrushStroke stroke) {
21 | 
22 |         Brush brush = stroke.getBrush();
23 | 
24 |         Random random = new Random(stroke.getSeed());
25 | 
26 |         gc.save();
27 | 
28 |         gc.setLineCap(StrokeLineCap.ROUND);
29 |         gc.setStroke(stroke.getColor());
30 | 
31 |         for (Bristle bristle : brush.getBristles()) {
32 | 
33 |             renderBristle(
34 |                     gc,
35 |                     bristle,
36 |                     stroke,
37 |                     random
38 |             );
39 |         }
40 | 
41 |         gc.restore();
42 |     }
```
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

```java
// rendering/BrushRenderer.java  (lines 44-92)
44 |     /**
45 |      * Renders a stroke as a single thick line approximating the
46 |      * whole brush's footprint, instead of every individual
47 |      * bristle. Used during fitness evaluation, where thousands
48 |      * of strokes are rendered per generation and per-bristle
49 |      * fidelity doesn't affect the fitness ranking enough to be
50 |      * worth its cost. The full render() above is still used for
51 |      * displaying the final result.
52 |      */
53 |     public void renderProxy(GraphicsContext gc, BrushStroke stroke) {
54 | 
55 |         Brush brush = stroke.getBrush();
56 | 
57 |         double mainAngle = Math.toRadians(stroke.getAngle());
58 | 
59 |         double halfLength = stroke.getLength() / 2.0;
60 | 
61 |         double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
62 |         double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;
63 | 
64 |         double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
65 |         double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;
66 | 
67 |         double perpendicularX = -Math.sin(mainAngle);
68 |         double perpendicularY = Math.cos(mainAngle);
69 | 
70 |         double bend = stroke.getCurvature() * stroke.getLength();
71 | 
72 |         double controlX = stroke.getX() + perpendicularX * bend;
73 |         double controlY = stroke.getY() + perpendicularY * bend;
74 | 
75 |         double footprintWidth =
76 |                 brush.getBristleWidth()
77 |                 + brush.getBristles().size() * brush.getBristleSpacing();
78 | 
79 |         gc.save();
80 | 
81 |         gc.setLineCap(StrokeLineCap.ROUND);
82 |         gc.setStroke(stroke.getColor());
83 |         gc.setGlobalAlpha(stroke.getOpacity());
84 |         gc.setLineWidth(footprintWidth);
85 | 
86 |         gc.beginPath();
87 |         gc.moveTo(startX, startY);
88 |         gc.quadraticCurveTo(controlX, controlY, endX, endY);
89 |         gc.stroke();
90 | 
91 |         gc.restore();
92 |     }
```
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

```java
// rendering/BrushRenderer.java  (lines 94-146)
 94 |     /**
 95 |      * Renders one bristle travelling along the
 96 |      * complete stroke path.
 97 |      */
 98 |     private void renderBristle(
 99 |             GraphicsContext gc,
100 |             Bristle bristle,
101 |             BrushStroke stroke,
102 |             Random random
103 |     ) {
104 | 
105 |         double mainAngle =
106 |                 Math.toRadians(stroke.getAngle());
107 | 
108 |         /*
109 |          * Position of this bristle within
110 |          * the brush head.
111 |          */
112 |         double perpendicularX =
113 |                 -Math.sin(mainAngle);
114 | 
115 |         double perpendicularY =
116 |                 Math.cos(mainAngle);
117 | 
118 |         double startX =
119 |                 stroke.getX()
120 |                 + perpendicularX * bristle.getOffsetX()
121 |                 + Math.cos(mainAngle) * bristle.getOffsetY();
122 | 
123 |         double startY =
124 |                 stroke.getY()
125 |                 + perpendicularY * bristle.getOffsetX()
126 |                 + Math.sin(mainAngle) * bristle.getOffsetY();
127 | 
128 |         /*
129 |          * Individual bristles don't all travel
130 |          * exactly the same distance.
131 |          */
132 |         double bristleLength =
133 |                 stroke.getLength()
134 |                 * (bristle.getLength() / 50.0);
135 | 
136 |         /*
137 |          * Small random variation in direction.
138 |          */
139 |         double angleVariation =
140 |                 Math.toRadians(
141 |                         bristle.getAngle()
142 |                 );
143 | 
144 |         double finalAngle =
145 |                 mainAngle + angleVariation;
146 | 
```
- **L94–97 Javadoc:** a bristle "travelling along the complete stroke path".
- **L105–106** `mainAngle` in radians.
- **L112–116** Perpendicular unit vector (across the brush).
- **L118–121** **Start X** = stroke.x + perp.x × `offsetX` + cos × `offsetY`. The bristle's `offsetX` shifts it **sideways** (that's the comb layout); its `offsetY` shifts it **along** the stroke (staggered tips).
- **L123–126** Same for Y with `sin`.
- **L132–134** `bristleLength = stroke.length × (bristle.length / 50)`. The bristle's own length (33.75–56.25 for nominal 45) divided by 50 → a factor ≈ 0.675…1.125. So bristles travel *different* distances ("Individual bristles don't all travel exactly the same distance").
- **L139–142** `angleVariation` = the bristle's small direction error (σ ≈ 4°) in radians.
- **L144–145** `finalAngle = mainAngle + angleVariation`.

```java
// rendering/BrushRenderer.java  (lines 147-228)
147 |         /*
148 |          * Draw the bristle as a sequence of
149 |          * small connected paint deposits.
150 |          */
151 |         int segments = 80;
152 | 
153 |         double previousX = startX;
154 |         double previousY = startY;
155 | 
156 |         for (int i = 1; i <= segments; i++) {
157 | 
158 |             double progress =
159 |                     (double) i / segments;
160 | 
161 |             /*
162 |              * Add a small amount of irregularity
163 |              * to the bristle path.
164 |              */
165 |             double jitter =
166 |                     Math.sin(progress * Math.PI * 3
167 |                             + bristle.getOffsetX())
168 |                     * 0.8;
169 | 
170 |             /*
171 |              * The stroke's overall curvature: zero at both ends
172 |              * and maximal at the midpoint, matching a quadratic
173 |              * Bezier from the stroke's start to end whose control
174 |              * point sits curvature*length off the straight line
175 |              * (see BrushRenderer.renderProxy, which draws exactly
176 |              * that curve). All bristles bow together since this
177 |              * only depends on the stroke, not the bristle.
178 |              */
179 |             double bend =
180 |                     2 * progress * (1 - progress)
181 |                     * stroke.getCurvature() * stroke.getLength();
182 | 
183 |             double currentX =
184 |                     startX
185 |                     + Math.cos(finalAngle)
186 |                     * bristleLength
187 |                     * progress
188 |                     + perpendicularX * (jitter + bend);
189 | 
190 |             double currentY =
191 |                     startY
192 |                     + Math.sin(finalAngle)
193 |                     * bristleLength
194 |                     * progress
195 |                     + perpendicularY * (jitter + bend);
196 | 
197 |             /*
198 |              * Paint becomes slightly weaker toward
199 |              * the end of the stroke.
200 |              */
201 |             double paintStrength =
202 |                     1.0 - progress * 0.35;
203 | 
204 |             gc.setGlobalAlpha(
205 |                     stroke.getOpacity()
206 |                     * paintStrength
207 |             );
208 | 
209 |             /*
210 |              * Slight variation in bristle width.
211 |              */
212 |             double width =
213 |                     bristle.getWidth()
214 |                     * (0.8 + random.nextDouble() * 0.4);
215 | 
216 |             gc.setLineWidth(width);
217 | 
218 |             gc.strokeLine(
219 |                     previousX,
220 |                     previousY,
221 |                     currentX,
222 |                     currentY
223 |             );
224 | 
225 |             previousX = currentX;
226 |             previousY = currentY;
227 |         }
228 |     }
```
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

```java
// rendering/CanvasRenderer.java  (lines 1-57)
 1 | package src.rendering;
 2 | 
 3 | import javafx.scene.canvas.Canvas;
 4 | import javafx.scene.canvas.GraphicsContext;
 5 | import javafx.scene.image.Image;
 6 | import javafx.scene.image.WritableImage;
 7 | import javafx.scene.paint.Color;
 8 | 
 9 | import src.model.BrushStroke;
10 | import src.model.Individual;
11 | 
12 | public class CanvasRenderer {
13 | 
14 |     private double width;
15 |     private double height;
16 | 
17 |     private Color backgroundColor;
18 | 
19 |     /**
20 |      * Nullable. When set (by a completed coarse-to-fine stage),
21 |      * this is drawn as the background instead of a flat fill,
22 |      * so the next stage's strokes build on top of it.
23 |      */
24 |     private Image backgroundImage;
25 | 
26 |     private BrushRenderer brushRenderer;
27 | 
28 |     public CanvasRenderer(
29 |             double width,
30 |             double height
31 |     ) {
32 |         this(width, height, Color.WHITE);
33 |     }
34 | 
35 |     /**
36 |      * @param backgroundColor Canvas colour before any strokes
37 |      *        are painted. Initializing this to the target
38 |      *        image's mean colour (rather than white) means
39 |      *        transparent strokes start building on a base tone
40 |      *        that's already approximately right.
41 |      */
42 |     public CanvasRenderer(
43 |             double width,
44 |             double height,
45 |             Color backgroundColor
46 |     ) {
47 |         this.width = width;
48 |         this.height = height;
49 |         this.backgroundColor = backgroundColor;
50 | 
51 |         this.brushRenderer =
52 |                 new BrushRenderer();
53 |     }
54 | 
55 |     public void setBackgroundImage(Image backgroundImage) {
56 |         this.backgroundImage = backgroundImage;
57 |     }
```
- **L14–15** `width`, `height` — canvas size.
- **L17** `Color backgroundColor` — the starting colour.
- **L19–24** `Image backgroundImage` — **nullable**. When set, it replaces the flat colour: it is the *frozen result of earlier stages*.
- **L26** `BrushRenderer brushRenderer` — the delegate that draws individual strokes.
- **L28–33** Convenience constructor → white background (calls the main constructor via `this(...)`).
- **L35–53** Main constructor. The Javadoc explains the choice of background: using the target's **mean colour** (not white) "means transparent strokes start building on a base tone that's already approximately right".
- **L55–57** `setBackgroundImage` — called by `EvolutionRunner.beginStage` when moving to the next stage.

```java
// rendering/CanvasRenderer.java  (lines 59-128)
 59 |     /**
 60 |      * Fast render used during fitness evaluation (proxy strokes).
 61 |      */
 62 |     public Image renderToImage(Individual individual) {
 63 |         return render(individual, false);
 64 |     }
 65 | 
 66 |     /**
 67 |      * Full bristle-detail render, used for display and for
 68 |      * flattening a completed stage into the next stage's
 69 |      * background.
 70 |      */
 71 |     public Image renderToImageFull(Individual individual) {
 72 |         return render(individual, true);
 73 |     }
 74 | 
 75 |     private Image render(
 76 |             Individual individual,
 77 |             boolean fullDetail
 78 |     ) {
 79 | 
 80 |         // Create an off-screen canvas
 81 |         Canvas canvas =
 82 |                 new Canvas(width, height);
 83 | 
 84 |         GraphicsContext gc =
 85 |                 canvas.getGraphicsContext2D();
 86 | 
 87 |         if (backgroundImage != null) {
 88 |             gc.drawImage(backgroundImage, 0, 0, width, height);
 89 |         } else {
 90 |             gc.setFill(backgroundColor);
 91 |             gc.fillRect(0, 0, width, height);
 92 |         }
 93 | 
 94 |         for (BrushStroke stroke :
 95 |                 individual.getStrokes()) {
 96 | 
 97 |             if (fullDetail) {
 98 |                 brushRenderer.render(gc, stroke);
 99 |             } else {
100 |                 brushRenderer.renderProxy(gc, stroke);
101 |             }
102 |         }
103 | 
104 |         /*
105 |          * Convert the canvas into an image.
106 |          */
107 |         WritableImage image =
108 |                 new WritableImage(
109 |                         (int) width,
110 |                         (int) height
111 |                 );
112 | 
113 |         canvas.snapshot(
114 |                 null,
115 |                 image
116 |         );
117 | 
118 |         return image;
119 |     }
120 | 
121 |     public double getWidth() {
122 |         return width;
123 |     }
124 | 
125 |     public double getHeight() {
126 |         return height;
127 |     }
128 | }
```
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

```java
// rendering/FastCanvasRenderer.java  (lines 1-34)
 1 | package src.rendering;
 2 | 
 3 | import java.awt.BasicStroke;
 4 | import java.awt.Color;
 5 | import java.awt.Graphics2D;
 6 | import java.awt.RenderingHints;
 7 | import java.awt.geom.QuadCurve2D;
 8 | import java.awt.image.BufferedImage;
 9 | 
10 | import javafx.scene.image.Image;
11 | import javafx.scene.image.PixelReader;
12 | 
13 | import src.model.Brush;
14 | import src.model.BrushStroke;
15 | import src.model.Individual;
16 | 
17 | /**
18 |  * Java2D counterpart to CanvasRenderer's fast/proxy path, used
19 |  * exclusively during fitness evaluation. Rendering onto a
20 |  * BufferedImage instead of a JavaFX Canvas has no dependency on
21 |  * the JavaFX Application Thread, so a whole population's fitness
22 |  * can be evaluated in parallel across CPU cores (see
23 |  * EvolutionEngine.evaluatePopulation) instead of being serialized
24 |  * on the FX thread. Display rendering (full bristle detail, shown
25 |  * to the user) still goes through CanvasRenderer/BrushRenderer,
26 |  * unaffected by this class.
27 |  */
28 | public class FastCanvasRenderer {
29 | 
30 |     private final int width;
31 |     private final int height;
32 | 
33 |     private final Color backgroundColor;
34 | 
```
- **L3–8** Java2D (`java.awt`) imports: `BasicStroke`, `Graphics2D`, `RenderingHints`, `QuadCurve2D`, `BufferedImage`. **L10–11** JavaFX `Image`/`PixelReader` (used only to import a frozen background).
- **L17–27 Javadoc (key paragraph):** rendering onto a `BufferedImage` "has no dependency on the JavaFX Application Thread, so a whole population's fitness can be evaluated in parallel across CPU cores … instead of being serialized on the FX thread."
- **L30–31** `final int width/height`. **L33** `final Color backgroundColor` — `java.awt.Color` (not JavaFX).

```java
// rendering/FastCanvasRenderer.java  (lines 35-72)
35 |     /**
36 |      * Nullable. When set (by a completed coarse-to-fine stage),
37 |      * this is drawn as the background instead of a flat fill, so
38 |      * the next stage's strokes build on top of it. Copied once per
39 |      * stage, not per evaluation.
40 |      */
41 |     private BufferedImage backgroundImage;
42 | 
43 |     /**
44 |      * One scratch image per worker thread, reused across every
45 |      * evaluation that thread performs instead of allocating a
46 |      * fresh image each time. A long run evaluates a huge number of
47 |      * individuals (population size x generations x however many
48 |      * stages it takes to converge), and with a parallel population
49 |      * evaluation each thread redraws its own buffer independently,
50 |      * so per-thread reuse is both safe and where the allocation
51 |      * savings actually add up: unbounded per-call allocation here
52 |      * is what drove a multi-hour run into a native
53 |      * out-of-memory crash (extreme GC churn, not a logic bug).
54 |      */
55 |     private final ThreadLocal<BufferedImage> scratchImage;
56 | 
57 |     public FastCanvasRenderer(
58 |             int width,
59 |             int height,
60 |             javafx.scene.paint.Color backgroundColor
61 |     ) {
62 |         this.width = width;
63 |         this.height = height;
64 |         this.backgroundColor = toAwtColor(backgroundColor);
65 | 
66 |         this.scratchImage = ThreadLocal.withInitial(() -> new BufferedImage(
67 |                 this.width, this.height, BufferedImage.TYPE_INT_RGB));
68 |     }
69 | 
70 |     public void setBackgroundImage(Image fxImage) {
71 |         this.backgroundImage = toBufferedImage(fxImage);
72 |     }
```
- **L41** `BufferedImage backgroundImage` — nullable, a pixel copy of the frozen JavaFX background, "Copied once per stage, not per evaluation."
- **L43–55 Javadoc + L55** `ThreadLocal<BufferedImage> scratchImage`: **one scratch image per worker thread**, reused for every evaluation. The comment records the lesson: unbounded per-call allocation "drove a multi-hour run into a native out-of-memory crash (extreme GC churn, not a logic bug)".
- **L57–68** Constructor stores size, converts the JavaFX colour to AWT (`toAwtColor`), and creates the `ThreadLocal` with `ThreadLocal.withInitial(...)`: **the lambda runs lazily, the first time each thread calls `.get()`**, creating an 800×600 `TYPE_INT_RGB` image (4 bytes/pixel, no alpha channel — the canvas is always opaque).
- **L70–72** `setBackgroundImage` converts the frozen JavaFX image once.

## 3.2 `renderProxy(Individual)`

```java
// rendering/FastCanvasRenderer.java  (lines 74-110)
 74 |     /**
 75 |      * Renders a stroke as a single thick line approximating the
 76 |      * whole brush's footprint (matching BrushRenderer.renderProxy),
 77 |      * onto this thread's reused scratch BufferedImage. Safe to
 78 |      * call concurrently from multiple threads: each thread only
 79 |      * ever touches its own scratch image, and all threads only
 80 |      * read (never write) the shared backgroundImage. The returned
 81 |      * image is only valid until this thread's next renderProxy()
 82 |      * call - callers must finish reading it (as
 83 |      * PyramidFitness.calculateFitness does, synchronously, before
 84 |      * returning) rather than retaining it.
 85 |      */
 86 |     public BufferedImage renderProxy(Individual individual) {
 87 | 
 88 |         BufferedImage image = scratchImage.get();
 89 | 
 90 |         Graphics2D g2 = image.createGraphics();
 91 | 
 92 |         g2.setRenderingHint(
 93 |                 RenderingHints.KEY_ANTIALIASING,
 94 |                 RenderingHints.VALUE_ANTIALIAS_ON);
 95 | 
 96 |         if (backgroundImage != null) {
 97 |             g2.drawImage(backgroundImage, 0, 0, width, height, null);
 98 |         } else {
 99 |             g2.setColor(backgroundColor);
100 |             g2.fillRect(0, 0, width, height);
101 |         }
102 | 
103 |         for (BrushStroke stroke : individual.getStrokes()) {
104 |             drawProxyStroke(g2, stroke);
105 |         }
106 | 
107 |         g2.dispose();
108 | 
109 |         return image;
110 |     }
```
- **L74–85 Javadoc — thread-safety argument:** each thread touches only its own scratch image; all threads only *read* the shared `backgroundImage`; and the returned image is only valid until this thread's next call — callers must finish reading it first (`PyramidFitness.calculateFitness` does).
- **L88** `scratchImage.get()` — this thread's own image.
- **L90** `createGraphics()` — get a `Graphics2D` to draw into it.
- **L92–94** **Anti-aliasing ON** — smooth edges; matches the smooth look and avoids jagged "staircase" error.
- **L96–101** Reset the canvas: draw the frozen background (stretched to `width×height`) or fill with the flat mean colour. **This overwrites the previous individual's picture**, which is why reuse is safe.
- **L103–105** Draw each stroke **in order** (painter's algorithm).
- **L107** `g2.dispose()` — release native graphics resources (important to avoid leaks over millions of calls).
- **L109** return the scratch image.

## 3.3 `drawProxyStroke`

```java
// rendering/FastCanvasRenderer.java  (lines 112-154)
112 |     private void drawProxyStroke(Graphics2D g2, BrushStroke stroke) {
113 | 
114 |         double mainAngle = Math.toRadians(stroke.getAngle());
115 |         double halfLength = stroke.getLength() / 2.0;
116 | 
117 |         double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
118 |         double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;
119 | 
120 |         double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
121 |         double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;
122 | 
123 |         double perpendicularX = -Math.sin(mainAngle);
124 |         double perpendicularY = Math.cos(mainAngle);
125 | 
126 |         double bend = stroke.getCurvature() * stroke.getLength();
127 | 
128 |         double controlX = stroke.getX() + perpendicularX * bend;
129 |         double controlY = stroke.getY() + perpendicularY * bend;
130 | 
131 |         Brush brush = stroke.getBrush();
132 | 
133 |         float footprintWidth = (float) (
134 |                 brush.getBristleWidth()
135 |                 + brush.getBristles().size() * brush.getBristleSpacing());
136 | 
137 |         javafx.scene.paint.Color fxColor = stroke.getColor();
138 | 
139 |         int alpha = (int) Math.round(clamp01(stroke.getOpacity()) * 255);
140 | 
141 |         g2.setColor(new Color(
142 |                 (float) fxColor.getRed(),
143 |                 (float) fxColor.getGreen(),
144 |                 (float) fxColor.getBlue(),
145 |                 alpha / 255f));
146 | 
147 |         g2.setStroke(new BasicStroke(
148 |                 Math.max(footprintWidth, 0.1f),
149 |                 BasicStroke.CAP_ROUND,
150 |                 BasicStroke.JOIN_ROUND));
151 | 
152 |         g2.draw(new QuadCurve2D.Double(
153 |                 startX, startY, controlX, controlY, endX, endY));
154 |     }
```
- **L114–129** The **same geometry** as `BrushRenderer.renderProxy`: start/end = centre ∓ direction × halfLength; control = centre + perpendicular × (curvature × length).
- **L131–135** Footprint width (22 px), cast to `float` as `BasicStroke` requires.
- **L137** `fxColor` — the stroke's JavaFX colour.
- **L139** `alpha = round(clamp01(opacity) × 255)` — AWT colours use an alpha of 0…255.
- **L141–145** `g2.setColor(new Color(r, g, b, alpha/255f))` — a colour *with* transparency, so `draw` blends with what is already there (source-over compositing).
- **L147–150** `BasicStroke(width, CAP_ROUND, JOIN_ROUND)`; `Math.max(footprintWidth, 0.1f)` guards against a zero/negative width.
- **L152–153** `g2.draw(new QuadCurve2D.Double(start, control, end))` — draw the Bézier outline with that thick pen.

## 3.4 Helpers

```java
// rendering/FastCanvasRenderer.java  (lines 156-199)
156 |     /**
157 |      * Copies a JavaFX Image into a BufferedImage pixel-for-pixel.
158 |      * Both represent pixels as packed ARGB ints, so this is a
159 |      * direct copy with no colour-space work, and avoids pulling in
160 |      * the javafx.swing module just for this one conversion.
161 |      */
162 |     private static BufferedImage toBufferedImage(Image fxImage) {
163 | 
164 |         int w = (int) Math.round(fxImage.getWidth());
165 |         int h = (int) Math.round(fxImage.getHeight());
166 | 
167 |         BufferedImage buffered = new BufferedImage(
168 |                 w, h, BufferedImage.TYPE_INT_RGB);
169 | 
170 |         PixelReader reader = fxImage.getPixelReader();
171 | 
172 |         for (int y = 0; y < h; y++) {
173 |             for (int x = 0; x < w; x++) {
174 |                 buffered.setRGB(x, y, reader.getArgb(x, y));
175 |             }
176 |         }
177 | 
178 |         return buffered;
179 |     }
180 | 
181 |     private static Color toAwtColor(javafx.scene.paint.Color c) {
182 |         return new Color(
183 |                 (float) c.getRed(),
184 |                 (float) c.getGreen(),
185 |                 (float) c.getBlue());
186 |     }
187 | 
188 |     private static double clamp01(double value) {
189 |         return Math.max(0.0, Math.min(1.0, value));
190 |     }
191 | 
192 |     public int getWidth() {
193 |         return width;
194 |     }
195 | 
196 |     public int getHeight() {
197 |         return height;
198 |     }
199 | }
```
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
