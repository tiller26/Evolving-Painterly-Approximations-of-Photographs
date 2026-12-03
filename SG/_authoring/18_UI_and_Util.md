# 18 — Walkthrough: `ui` and `util` packages

**Files:** `ui/ControlPanel.java` (86 lines), `ui/MainWindow.java` (286 lines), `util/FitnessLogger.java` (41 lines).

These are the *least algorithmic* files — know them well enough to explain the layout, the ROI-mask idea, and the CSV log, but the examiners' main focus will be elsewhere.

**Theory you need:** JavaFX scene graph (Stage → Scene → Node tree), layout containers (`VBox`, `HBox`, `BorderPane`, `StackPane`, `Group`), `Canvas`, listeners/lambdas, `snapshot`.

---

# 1. `ControlPanel.java` — the sidebar

@@CODE ui/ControlPanel.java 1-59

- **L13** `public class ControlPanel extends VBox` — it **is** a vertical box; children are stacked top to bottom.
- **L15–19** the widgets as `final` fields so they can be exposed through getters: `brushSizeSlider`, `clearMaskButton`, `styleSlider`, `startButton`, `statusLabel`.
- **L23–25** `setSpacing(10)` (gap between children), `setPadding(new Insets(10))`, `setPrefWidth(220)` (the width `MainWindow` later subtracts when sizing the panes).
- **L27** `Label("ROI brush size")`. **L29–30** `Slider(5, 60, 25)` — min 5, max 60, initial 25 (the brush radius in pixels), tick labels shown.
- **L32** `Button("Clear Mask")`.
- **L34** `Label("Faithful ↔ Painterly")`. **L36–37** `Slider(0, 1, 0)` — **default 0 = pure accuracy**. This value becomes `painterlyWeight`.
- **L39** `Button("Start Evolution")`.
- **L41–48** `statusLabel` with explanatory text; **L48** `setWrapText(true)` so long text wraps inside 220 px.
- **L50–58** `getChildren().addAll(...)` — add all widgets in the order shown.

@@CODE ui/ControlPanel.java 61-86

- **L61–63, L71–73, L75–77, L79–81, L83–85** getters. The Javadoc at L65–70 documents the slider semantic: 0 = pure pixel accuracy, 1 = fully weighted toward painterly traits.

---

# 2. `MainWindow.java` — layout, ROI mask, live panes

## 2.1 Fields

@@CODE ui/MainWindow.java 32-48

- **L34–35** canvas size (800×600).
- **L37** `maskCanvas` — a transparent `Canvas` placed **on top of** the target image; the user paints on it.
- **L38–39** `targetView` (`ImageView` showing the target) and `targetStack` (a `StackPane` that overlays the mask on the image).
- **L40–41** `liveViewBiased`, `liveViewRandom` — `ImageView`s for the two evolving paintings.
- **L42–43** labels that display each run's fitness.
- **L44** `controlPanel`. **L46** `stage`. **L48** `brushRadius = 25` (updated by the slider).

## 2.2 Constructor: building the scene

@@CODE ui/MainWindow.java 50-83

- **L57–59** store stage and size. **L61** create the control panel.
- **L63–66** target `ImageView` forced to the canvas size (`setPreserveRatio(false)`).
- **L68–69** the mask `Canvas` and `clearMask()` to make it empty.
- **L71–72** mouse handlers: **dragged** and **pressed** both call `paintAt` → painting works while dragging and on a single click. `this::paintAt` is a method reference.
- **L74–77** a **listener** on the brush-size slider's `valueProperty()`: `(observable, old, new) -> brushRadius = new.doubleValue()` — JavaFX **properties** notify listeners when a value changes.
- **L79–80** "Clear Mask" button → `clearMask()`.
- **L82–83** `targetStack = new StackPane(targetView, maskCanvas)` — children are layered; the later child (the mask) is drawn **on top**.

@@CODE ui/MainWindow.java 85-147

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

@@CODE ui/MainWindow.java 149-202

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

@@CODE ui/MainWindow.java 204-259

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

@@CODE ui/MainWindow.java 261-286

- **L261–263** getter for the control panel (used by `Main` to find the Start button).
- **L269–272 `updateBiasedPainting(image, fitness)`** — `setImage(image)` and set the label with `String.format("fitness: %.4f", fitness)` (4 decimal places).
- **L278–281** same for the random pane.
- **L283–285 `show()`** → `stage.show()`.

---

# 3. `FitnessLogger.java` — the CSV log

@@CODE util/FitnessLogger.java 1-41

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
