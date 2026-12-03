# 18 — Walkthrough: `ui` and `util` packages

**Files:** `ui/ControlPanel.java` (86 lines), `ui/MainWindow.java` (286 lines), `util/FitnessLogger.java` (41 lines).

These are the *least algorithmic* files — know them well enough to explain the layout, the ROI-mask idea, and the CSV log, but the examiners' main focus will be elsewhere.

**Theory you need:** JavaFX scene graph (Stage → Scene → Node tree), layout containers (`VBox`, `HBox`, `BorderPane`, `StackPane`, `Group`), `Canvas`, listeners/lambdas, `snapshot`.

---

# 1. `ControlPanel.java` — the sidebar

```java
// ui/ControlPanel.java  (lines 1-59)
 1 | package src.ui;
 2 | 
 3 | import javafx.geometry.Insets;
 4 | import javafx.scene.control.Button;
 5 | import javafx.scene.control.Label;
 6 | import javafx.scene.control.Slider;
 7 | import javafx.scene.layout.VBox;
 8 | 
 9 | /**
10 |  * Sidebar controls: ROI brush size, mask clearing, starting the
11 |  * evolution run, and a status readout.
12 |  */
13 | public class ControlPanel extends VBox {
14 | 
15 |     private final Slider brushSizeSlider;
16 |     private final Button clearMaskButton;
17 |     private final Slider styleSlider;
18 |     private final Button startButton;
19 |     private final Label statusLabel;
20 | 
21 |     public ControlPanel() {
22 | 
23 |         setSpacing(10);
24 |         setPadding(new Insets(10));
25 |         setPrefWidth(220);
26 | 
27 |         Label brushLabel = new Label("ROI brush size");
28 | 
29 |         brushSizeSlider = new Slider(5, 60, 25);
30 |         brushSizeSlider.setShowTickLabels(true);
31 | 
32 |         clearMaskButton = new Button("Clear Mask");
33 | 
34 |         Label styleLabel = new Label("Faithful ↔ Painterly");
35 | 
36 |         styleSlider = new Slider(0, 1, 0);
37 |         styleSlider.setShowTickLabels(false);
38 | 
39 |         startButton = new Button("Start Evolution");
40 | 
41 |         statusLabel = new Label(
42 |                 "Paint over the regions you want the GA to "
43 |                 + "focus on, then press Start. Unpainted areas "
44 |                 + "still get evolved, just with lower priority. "
45 |                 + "The style slider trades pixel accuracy for "
46 |                 + "fewer, bigger, more curved strokes."
47 |         );
48 |         statusLabel.setWrapText(true);
49 | 
50 |         getChildren().addAll(
51 |                 brushLabel,
52 |                 brushSizeSlider,
53 |                 clearMaskButton,
54 |                 styleLabel,
55 |                 styleSlider,
56 |                 startButton,
57 |                 statusLabel
58 |         );
59 |     }
```
- **L13** `public class ControlPanel extends VBox` — it **is** a vertical box; children are stacked top to bottom.
- **L15–19** the widgets as `final` fields so they can be exposed through getters: `brushSizeSlider`, `clearMaskButton`, `styleSlider`, `startButton`, `statusLabel`.
- **L23–25** `setSpacing(10)` (gap between children), `setPadding(new Insets(10))`, `setPrefWidth(220)` (the width `MainWindow` later subtracts when sizing the panes).
- **L27** `Label("ROI brush size")`. **L29–30** `Slider(5, 60, 25)` — min 5, max 60, initial 25 (the brush radius in pixels), tick labels shown.
- **L32** `Button("Clear Mask")`.
- **L34** `Label("Faithful ↔ Painterly")`. **L36–37** `Slider(0, 1, 0)` — **default 0 = pure accuracy**. This value becomes `painterlyWeight`.
- **L39** `Button("Start Evolution")`.
- **L41–48** `statusLabel` with explanatory text; **L48** `setWrapText(true)` so long text wraps inside 220 px.
- **L50–58** `getChildren().addAll(...)` — add all widgets in the order shown.

```java
// ui/ControlPanel.java  (lines 61-86)
61 |     public Slider getBrushSizeSlider() {
62 |         return brushSizeSlider;
63 |     }
64 | 
65 |     /**
66 |      * 0 = pure pixel-accuracy fitness (the original behaviour), 1
67 |      * = fully weighted toward "painterly" traits (fewer, longer,
68 |      * more curved strokes) alongside accuracy. See
69 |      * PyramidFitness's painterlyWeight.
70 |      */
71 |     public Slider getStyleSlider() {
72 |         return styleSlider;
73 |     }
74 | 
75 |     public Button getClearMaskButton() {
76 |         return clearMaskButton;
77 |     }
78 | 
79 |     public Button getStartButton() {
80 |         return startButton;
81 |     }
82 | 
83 |     public Label getStatusLabel() {
84 |         return statusLabel;
85 |     }
86 | }
```
- **L61–63, L71–73, L75–77, L79–81, L83–85** getters. The Javadoc at L65–70 documents the slider semantic: 0 = pure pixel accuracy, 1 = fully weighted toward painterly traits.

---

# 2. `MainWindow.java` — layout, ROI mask, live panes

## 2.1 Fields

```java
// ui/MainWindow.java  (lines 32-48)
32 | public class MainWindow {
33 | 
34 |     private final double canvasWidth;
35 |     private final double canvasHeight;
36 | 
37 |     private final Canvas maskCanvas;
38 |     private final ImageView targetView;
39 |     private final StackPane targetStack;
40 |     private final ImageView liveViewBiased;
41 |     private final ImageView liveViewRandom;
42 |     private final Label fitnessLabelBiased;
43 |     private final Label fitnessLabelRandom;
44 |     private final ControlPanel controlPanel;
45 | 
46 |     private final Stage stage;
47 | 
48 |     private double brushRadius = 25;
```
- **L34–35** canvas size (800×600).
- **L37** `maskCanvas` — a transparent `Canvas` placed **on top of** the target image; the user paints on it.
- **L38–39** `targetView` (`ImageView` showing the target) and `targetStack` (a `StackPane` that overlays the mask on the image).
- **L40–41** `liveViewBiased`, `liveViewRandom` — `ImageView`s for the two evolving paintings.
- **L42–43** labels that display each run's fitness.
- **L44** `controlPanel`. **L46** `stage`. **L48** `brushRadius = 25` (updated by the slider).

## 2.2 Constructor: building the scene

```java
// ui/MainWindow.java  (lines 50-83)
50 |     public MainWindow(
51 |             Stage stage,
52 |             Image targetImage,
53 |             double canvasWidth,
54 |             double canvasHeight
55 |     ) {
56 | 
57 |         this.stage = stage;
58 |         this.canvasWidth = canvasWidth;
59 |         this.canvasHeight = canvasHeight;
60 | 
61 |         this.controlPanel = new ControlPanel();
62 | 
63 |         this.targetView = new ImageView(targetImage);
64 |         targetView.setFitWidth(canvasWidth);
65 |         targetView.setFitHeight(canvasHeight);
66 |         targetView.setPreserveRatio(false);
67 | 
68 |         this.maskCanvas = new Canvas(canvasWidth, canvasHeight);
69 |         clearMask();
70 | 
71 |         maskCanvas.setOnMouseDragged(this::paintAt);
72 |         maskCanvas.setOnMousePressed(this::paintAt);
73 | 
74 |         controlPanel.getBrushSizeSlider()
75 |                 .valueProperty()
76 |                 .addListener((obs, oldVal, newVal) ->
77 |                         brushRadius = newVal.doubleValue());
78 | 
79 |         controlPanel.getClearMaskButton()
80 |                 .setOnAction(event -> clearMask());
81 | 
82 |         this.targetStack =
83 |                 new StackPane(targetView, maskCanvas);
```
- **L57–59** store stage and size. **L61** create the control panel.
- **L63–66** target `ImageView` forced to the canvas size (`setPreserveRatio(false)`).
- **L68–69** the mask `Canvas` and `clearMask()` to make it empty.
- **L71–72** mouse handlers: **dragged** and **pressed** both call `paintAt` → painting works while dragging and on a single click. `this::paintAt` is a method reference.
- **L74–77** a **listener** on the brush-size slider's `valueProperty()`: `(observable, old, new) -> brushRadius = new.doubleValue()` — JavaFX **properties** notify listeners when a value changes.
- **L79–80** "Clear Mask" button → `clearMask()`.
- **L82–83** `targetStack = new StackPane(targetView, maskCanvas)` — children are layered; the later child (the mask) is drawn **on top**.

```java
// ui/MainWindow.java  (lines 85-147)
 85 |         /*
 86 |          * Canvas has no fitWidth/fitHeight like ImageView, so it's
 87 |          * scaled to fit via a transform instead. Wrapped in a
 88 |          * Group (rather than scaling targetStack directly inside
 89 |          * leftPane) because a Group's own layout bounds are
 90 |          * computed from its children's *transformed* bounds, so
 91 |          * the surrounding VBox/HBox lay out around the scaled-down
 92 |          * size instead of the original 1:1 canvas size.
 93 |          */
 94 |         Group targetGroup = new Group(targetStack);
 95 | 
 96 |         this.liveViewBiased = new ImageView();
 97 |         liveViewBiased.setPreserveRatio(false);
 98 | 
 99 |         this.liveViewRandom = new ImageView();
100 |         liveViewRandom.setPreserveRatio(false);
101 | 
102 |         this.fitnessLabelBiased = new Label("fitness: -");
103 |         this.fitnessLabelRandom = new Label("fitness: -");
104 | 
105 |         StackPane liveStackBiased = new StackPane(liveViewBiased);
106 |         liveStackBiased.setStyle("-fx-background-color: #1e1e1e;");
107 | 
108 |         StackPane liveStackRandom = new StackPane(liveViewRandom);
109 |         liveStackRandom.setStyle("-fx-background-color: #1e1e1e;");
110 | 
111 |         VBox leftPane = new VBox(8, new Label("Target"), targetGroup);
112 |         leftPane.setAlignment(Pos.CENTER);
113 | 
114 |         VBox middlePane = new VBox(8,
115 |                 new Label("Biased Init (target-informed)"),
116 |                 liveStackBiased,
117 |                 fitnessLabelBiased);
118 |         middlePane.setAlignment(Pos.CENTER);
119 | 
120 |         VBox rightPane = new VBox(8,
121 |                 new Label("Random Init"),
122 |                 liveStackRandom,
123 |                 fitnessLabelRandom);
124 |         rightPane.setAlignment(Pos.CENTER);
125 | 
126 |         HBox imagesRow = new HBox(30, leftPane, middlePane, rightPane);
127 |         imagesRow.setAlignment(Pos.CENTER);
128 |         imagesRow.setPadding(new Insets(20));
129 | 
130 |         BorderPane root = new BorderPane();
131 |         root.setCenter(imagesRow);
132 |         root.setRight(controlPanel);
133 | 
134 |         Scene scene = new Scene(root);
135 | 
136 |         scene.widthProperty().addListener((obs, oldVal, newVal) ->
137 |                 applyResponsiveSizing(newVal.doubleValue(), scene.getHeight()));
138 | 
139 |         scene.heightProperty().addListener((obs, oldVal, newVal) ->
140 |                 applyResponsiveSizing(scene.getWidth(), newVal.doubleValue()));
141 | 
142 |         stage.setTitle("Evolutionary Art");
143 |         stage.setScene(scene);
144 |         stage.setMaximized(true);
145 | 
146 |         applyResponsiveSizing(scene.getWidth(), scene.getHeight());
147 |     }
```
- **L85–94 comment:** `Canvas` has no `fitWidth/fitHeight` (unlike `ImageView`), so the target stack is scaled via a **transform**. It's wrapped in a `Group` because "a Group's own layout bounds are computed from its children's *transformed* bounds, so the surrounding VBox/HBox lay out around the scaled-down size instead of the original 1:1 canvas size."
- **L96–100** the two live `ImageView`s (no image yet).
- **L102–103** fitness labels start as `"fitness: -"`.
- **L105–109** each live view in a `StackPane` with a dark background `#1e1e1e` (CSS via `setStyle`).
- **L111–124** three columns as `VBox`es (8 px spacing, centred): **Target**, **Biased Init (target-informed)**, **Random Init**, each with a title label (and fitness label for the two live ones).
- **L126–128** `HBox imagesRow(30, left, middle, right)` — the three columns side by side with 30 px gaps, centred, 20 px padding.
- **L130–132** `BorderPane root` — `setCenter(imagesRow)`, `setRight(controlPanel)`.
- **L134** `Scene scene = new Scene(root)`.
- **L136–140** listeners on **scene width and height**: whenever the window is resized, call `applyResponsiveSizing`.
- **L142–144** title "Evolutionary Art", set the scene, **maximise**.
- **L146** initial sizing call.

## 2.3 Responsive sizing

```java
// ui/MainWindow.java  (lines 149-202)
149 |     /**
150 |      * Sizes the target pane and both live-painting panes so all
151 |      * three, plus the control panel, fit side by side within the
152 |      * current window instead of the fixed 800x600-per-pane layout
153 |      * overflowing it. Keeps each pane at the canvas's 4:3 aspect
154 |      * ratio and never scales up past the canvas's native
155 |      * resolution (only down), so a maximized window doesn't
156 |      * upscale the painting into blurriness.
157 |      */
158 |     private void applyResponsiveSizing(double sceneWidth, double sceneHeight) {
159 | 
160 |         if (sceneWidth <= 0 || sceneHeight <= 0) {
161 |             return;
162 |         }
163 | 
164 |         double paneCount = 3;
165 |         double paneSpacing = 30;
166 |         double rowHorizontalPadding = 40;
167 | 
168 |         double availableWidth =
169 |                 sceneWidth
170 |                 - controlPanel.getPrefWidth()
171 |                 - rowHorizontalPadding
172 |                 - paneSpacing * (paneCount - 1);
173 | 
174 |         // Title label + fitness label + VBox spacing above/below
175 |         // each pane's image.
176 |         double perPaneChromeHeight = 70;
177 |         double rowVerticalPadding = 40;
178 | 
179 |         double availableHeight =
180 |                 sceneHeight - rowVerticalPadding - perPaneChromeHeight;
181 | 
182 |         double aspect = canvasHeight / canvasWidth;
183 | 
184 |         double paneWidth = Math.min(
185 |                 availableWidth / paneCount,
186 |                 availableHeight / aspect);
187 | 
188 |         // Never smaller than a usable minimum, never upscaled
189 |         // past the canvas's native resolution.
190 |         paneWidth = Math.max(120, Math.min(paneWidth, canvasWidth));
191 | 
192 |         double paneHeight = paneWidth * aspect;
193 | 
194 |         targetStack.setScaleX(paneWidth / canvasWidth);
195 |         targetStack.setScaleY(paneHeight / canvasHeight);
196 | 
197 |         liveViewBiased.setFitWidth(paneWidth);
198 |         liveViewBiased.setFitHeight(paneHeight);
199 | 
200 |         liveViewRandom.setFitWidth(paneWidth);
201 |         liveViewRandom.setFitHeight(paneHeight);
202 |     }
```
- **L149–157 Javadoc:** make the three panes + control panel fit side by side; keep 4:3; **never upscale beyond native 800 px** (only down) so a maximised window doesn't blur.
- **L160–162** guard: ignore a zero/negative scene size (happens before layout).
- **L164–166** `paneCount = 3`, `paneSpacing = 30`, `rowHorizontalPadding = 40`.
- **L168–172** `availableWidth = sceneWidth − controlPanelWidth − padding − spacing × 2`.
- **L176–180** `availableHeight = sceneHeight − verticalPadding − 70` (70 px reserved for title + fitness labels).
- **L182** `aspect = height/width = 0.75`.
- **L184–186** `paneWidth = min(availableWidth/3, availableHeight/aspect)` — the largest pane that fits both horizontally and vertically.
- **L190** clamp: at least 120 px, at most 800 px.
- **L192** `paneHeight = paneWidth × aspect`.
- **L194–195** scale the target stack by `paneWidth/800` (X) and `paneHeight/600` (Y).
- **L197–201** set `fitWidth/fitHeight` on the two live views.

## 2.4 The ROI mask: painting and reading it

```java
// ui/MainWindow.java  (lines 204-259)
204 |     private void paintAt(MouseEvent event) {
205 | 
206 |         GraphicsContext gc = maskCanvas.getGraphicsContext2D();
207 | 
208 |         gc.setFill(Color.color(1.0, 0.2, 0.2, 0.15));
209 | 
210 |         gc.fillOval(
211 |                 event.getX() - brushRadius,
212 |                 event.getY() - brushRadius,
213 |                 brushRadius * 2,
214 |                 brushRadius * 2
215 |         );
216 |     }
217 | 
218 |     private void clearMask() {
219 | 
220 |         GraphicsContext gc = maskCanvas.getGraphicsContext2D();
221 | 
222 |         gc.clearRect(0, 0, canvasWidth, canvasHeight);
223 |     }
224 | 
225 |     /**
226 |      * Reads the painted overlay's accumulated alpha as a
227 |      * per-pixel fitness weight: 1.0 where untouched, higher
228 |      * where the user painted more (repeated brushing stacks the
229 |      * translucent fill, so weight there increases gradually up
230 |      * to a cap).
231 |      */
232 |     public double[][] extractRoiWeight() {
233 | 
234 |         WritableImage snapshot = new WritableImage(
235 |                 (int) canvasWidth,
236 |                 (int) canvasHeight
237 |         );
238 | 
239 |         SnapshotParameters params = new SnapshotParameters();
240 |         params.setFill(Color.TRANSPARENT);
241 | 
242 |         maskCanvas.snapshot(params, snapshot);
243 | 
244 |         PixelReader reader = snapshot.getPixelReader();
245 | 
246 |         double[][] weight =
247 |                 new double[(int) canvasHeight][(int) canvasWidth];
248 | 
249 |         for (int y = 0; y < canvasHeight; y++) {
250 |             for (int x = 0; x < canvasWidth; x++) {
251 | 
252 |                 double alpha = reader.getColor(x, y).getOpacity();
253 | 
254 |                 weight[y][x] = 1.0 + alpha * 4.0;
255 |             }
256 |         }
257 | 
258 |         return weight;
259 |     }
```
- **L204–216 `paintAt(MouseEvent)`**
  - **L208** `setFill(Color.color(1.0, 0.2, 0.2, 0.15))` — **translucent red** (alpha 0.15).
  - **L210–215** `fillOval(x − r, y − r, 2r, 2r)` — a filled circle (an oval inside the bounding box) centred on the mouse. Because alpha is only 0.15, **painting repeatedly over the same spot builds up opacity** gradually.
- **L218–223 `clearMask`** — `clearRect` over the full canvas.
- **L225–231 Javadoc:** the accumulated alpha is read as a per-pixel fitness weight — "1.0 where untouched, higher where the user painted more … up to a cap".
- **L232–259 `extractRoiWeight`:**
  - **L234–237** make a `WritableImage` the size of the canvas.
  - **L239–240** `SnapshotParameters` with a **transparent** fill (so unpainted areas have alpha 0, not white).
  - **L242** `maskCanvas.snapshot(params, snapshot)` — rasterise the mask.
  - **L246–247** `weight[600][800]` (row-major `[y][x]`).
  - **L249–256** for each pixel: `alpha = reader.getColor(x,y).getOpacity()`; **`weight = 1.0 + alpha × 4.0`** → range **1.0 (untouched) … 5.0 (fully opaque)**.
  - Weights after *n* dabs: alpha = 1 − 0.85ⁿ → 1 dab: weight 1.6; 3 dabs: ≈ 2.5; 10 dabs: ≈ 4.2. Errors in painted regions count up to **5×** more in `PyramidFitness`.

**Why a painted mask?** An **interactive** way to tell the optimiser what matters ("this face region is important") with no change to the GA — it only changes the fitness weights.

## 2.5 Live-pane updates

```java
// ui/MainWindow.java  (lines 261-286)
261 |     public ControlPanel getControlPanel() {
262 |         return controlPanel;
263 |     }
264 | 
265 |     /**
266 |      * Pushes the current best-so-far (or the final result) of the
267 |      * target-informed ("biased" init) run into its live pane.
268 |      */
269 |     public void updateBiasedPainting(Image image, double fitness) {
270 |         liveViewBiased.setImage(image);
271 |         fitnessLabelBiased.setText(String.format("fitness: %.4f", fitness));
272 |     }
273 | 
274 |     /**
275 |      * Pushes the current best-so-far (or the final result) of the
276 |      * fully-random-init run into its live pane.
277 |      */
278 |     public void updateRandomPainting(Image image, double fitness) {
279 |         liveViewRandom.setImage(image);
280 |         fitnessLabelRandom.setText(String.format("fitness: %.4f", fitness));
281 |     }
282 | 
283 |     public void show() {
284 |         stage.show();
285 |     }
286 | }
```
- **L261–263** getter for the control panel (used by `Main` to find the Start button).
- **L269–272 `updateBiasedPainting(image, fitness)`** — `setImage(image)` and set the label with `String.format("fitness: %.4f", fitness)` (4 decimal places).
- **L278–281** same for the random pane.
- **L283–285 `show()`** → `stage.show()`.

---

# 3. `FitnessLogger.java` — the CSV log

```java
// util/FitnessLogger.java  (lines 1-41)
 1 | package src.util;
 2 | 
 3 | import java.io.FileWriter;
 4 | import java.io.IOException;
 5 | import java.io.PrintWriter;
 6 | 
 7 | /**
 8 |  * Appends fitness-per-generation rows to a CSV file so runs can
 9 |  * be turned into convergence plots for the report.
10 |  */
11 | public class FitnessLogger implements AutoCloseable {
12 | 
13 |     private final PrintWriter writer;
14 | 
15 |     public FitnessLogger(String filePath) {
16 | 
17 |         try {
18 |             writer = new PrintWriter(new FileWriter(filePath, false));
19 |             writer.println("mode,generation,fitness");
20 |             writer.flush();
21 | 
22 |         } catch (IOException e) {
23 |             throw new RuntimeException(
24 |                     "Could not open fitness log: " + filePath, e);
25 |         }
26 |     }
27 | 
28 |     public synchronized void log(
29 |             String mode,
30 |             int generation,
31 |             double fitness
32 |     ) {
33 |         writer.println(mode + "," + generation + "," + fitness);
34 |         writer.flush();
35 |     }
36 | 
37 |     @Override
38 |     public void close() {
39 |         writer.close();
40 |     }
41 | }
```
- **L7–10 Javadoc:** "Appends fitness-per-generation rows to a CSV file so runs can be turned into convergence plots for the report." (Note: the code actually **truncates** — see L18.)
- **L11** `implements AutoCloseable` — allows try-with-resources (`close()` is provided at L37).
- **L13** `final PrintWriter writer`.
- **L15–26 constructor:**
  - **L18** `new PrintWriter(new FileWriter(filePath, false))` — `false` = **do not append** → the file is **overwritten** each run.
  - **L19–20** write the header `mode,generation,fitness` and `flush()`.
  - **L22–25** `IOException` → rethrown as an unchecked `RuntimeException` with the file name (so the UI/CLI fails loudly if the file can't be opened).
- **L28–35 `log(mode, generation, fitness)`** — **`synchronized`** (only one thread at a time): both runners share one logger, and this keeps a row from being interleaved with another. Writes `mode,generation,fitness` and **flushes every row**, so the CSV is up to date even if the program is killed (important for long runs).
- **L37–40 `close()`**.

**Resulting file format** (e.g. `fitness_log_init_comparison.csv`):
```
mode,generation,fitness
biased-stage0,1,0.1477157504025608
random-stage0,1,0.1583266706...
```
Use it to plot **fitness vs generation**, one line per `biased`/`random` (strip the `-stageN` suffix).
