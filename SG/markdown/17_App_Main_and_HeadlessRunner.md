# 17 — Walkthrough: entry points (`app/Main.java`, `app/HeadlessRunner.java`)

(`EvolutionRunner`, the third file in `app`, has its own walkthrough: file 16.)

**Role:** start the program, load the target image, build the UI or run without one, and drive `EvolutionRunner.step()`.

**Theory you need:** JavaFX application lifecycle, the JavaFX Application Thread, `Platform.runLater`, `CountDownLatch`, lambdas, method references.

---

# 1. `Main.java` (121 lines) — the GUI application

## 1.1 Class and `start`

```java
// app/Main.java  (lines 1-43)
 1 | package src.app;
 2 | 
 3 | import javafx.application.Application;
 4 | import javafx.application.Platform;
 5 | import javafx.scene.image.Image;
 6 | import javafx.stage.Stage;
 7 | 
 8 | import src.image.TargetImageSampler;
 9 | import src.model.InitMode;
10 | import src.ui.MainWindow;
11 | import src.util.FitnessLogger;
12 | 
13 | public class Main extends Application {
14 | 
15 |     private static final double CANVAS_WIDTH = 800;
16 |     private static final double CANVAS_HEIGHT = 600;
17 | 
18 |     @Override
19 |     public void start(Stage stage) {
20 | 
21 |         Image targetImage = new Image(
22 |                 "file:C:/Users/matlo/Downloads/imaget.jpg",
23 |                 CANVAS_WIDTH,
24 |                 CANVAS_HEIGHT,
25 |                 false,
26 |                 true
27 |         );
28 | 
29 |         TargetImageSampler targetSampler = new TargetImageSampler(
30 |                 targetImage,
31 |                 (int) CANVAS_WIDTH,
32 |                 (int) CANVAS_HEIGHT
33 |         );
34 | 
35 |         MainWindow window = new MainWindow(
36 |                 stage, targetImage, CANVAS_WIDTH, CANVAS_HEIGHT);
37 | 
38 |         window.getControlPanel()
39 |                 .getStartButton()
40 |                 .setOnAction(event -> runEvolution(window, targetSampler));
41 | 
42 |         window.show();
43 |     }
```
- **L3** `javafx.application.Application` — the base class of every JavaFX program. You *extend* it and override `start`.
- **L13** `public class Main extends Application`.
- **L15–16** Canvas size constants **800 × 600** (4:3).
- **L18–19** `start(Stage stage)` — JavaFX calls this **on the JavaFX Application Thread** after the toolkit starts. `Stage` is the top-level window.
- **L21–27** `new Image("file:C:/Users/matlo/Downloads/imaget.jpg", 800, 600, false, true)` — load the target photo:
  - the string is a **file URL** (`file:` prefix) — **hard-coded** path (a portability limitation);
  - requested size 800×600, `preserveRatio = false` (stretch to exactly 4:3), `smooth = true` (high-quality scaling).
- **L29–33** `TargetImageSampler` — analyses that image once (Sobel, mean colour).
- **L35–36** `MainWindow window = new MainWindow(stage, targetImage, 800, 600)` — builds the UI (file 18).
- **L38–40** `window.getControlPanel().getStartButton().setOnAction(event -> runEvolution(window, targetSampler))` — attach an **event handler** (a **lambda**) to the Start button: when clicked, call `runEvolution`. Nothing evolves until the user presses Start (so they can paint the ROI mask first).
- **L42** `window.show()` — display the window.

## 1.2 `runEvolution` — set up the experiment

```java
// app/Main.java  (lines 45-74)
45 |     private void runEvolution(
46 |             MainWindow window,
47 |             TargetImageSampler targetSampler
48 |     ) {
49 | 
50 |         window.getControlPanel().getStartButton().setDisable(true);
51 | 
52 |         window.getControlPanel().getStatusLabel().setText(
53 |                 "Evolving... comparing biased (target-informed) vs "
54 |                 + "random initialization live."
55 |         );
56 | 
57 |         double[][] roiWeight = window.extractRoiWeight();
58 | 
59 |         double painterlyWeight =
60 |                 window.getControlPanel().getStyleSlider().getValue();
61 | 
62 |         FitnessLogger logger =
63 |                 new FitnessLogger("fitness_log_init_comparison.csv");
64 | 
65 |         EvolutionRunner biasedRunner = new EvolutionRunner(
66 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight,
67 |                 painterlyWeight, InitMode.TARGET_INFORMED, "biased", logger);
68 | 
69 |         EvolutionRunner randomRunner = new EvolutionRunner(
70 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight,
71 |                 painterlyWeight, InitMode.RANDOM, "random", logger);
72 | 
73 |         stepEvolution(window, biasedRunner, randomRunner, logger);
74 |     }
```
- **L50** disable the Start button (prevents starting twice).
- **L52–55** status text: "Evolving… comparing biased (target-informed) vs random initialization live."
- **L57** `roiWeight = window.extractRoiWeight()` — read the user's painted mask as a weight array (`[600][800]`, values 1…5).
- **L59–60** `painterlyWeight = styleSlider.getValue()` — 0…1 from the "Faithful ↔ Painterly" slider.
- **L62–63** `new FitnessLogger("fitness_log_init_comparison.csv")` — **one shared CSV** for both runs.
- **L65–67** `biasedRunner = new EvolutionRunner(…, InitMode.TARGET_INFORMED, "biased", logger)`.
- **L69–71** `randomRunner = new EvolutionRunner(…, InitMode.RANDOM, "random", logger)`.
- **L73** start the stepping loop.

**What this sets up — the project's central experiment:** two otherwise-identical runners (same target, ROI, slider, **same seed 42**, hence the *same brush*), differing only in `InitMode`. That is an **A/B test** with a controlled variable.

## 1.3 `stepEvolution` — the cooperative loop

```java
// app/Main.java  (lines 76-120)
 76 |     /**
 77 |      * Advances both runs by one step each, renders each one's
 78 |      * current best onto its own live painting pane, then
 79 |      * reschedules itself via Platform.runLater. Stepping both
 80 |      * runners once per call keeps them at the same generation
 81 |      * count throughout, so the two live panes are always showing a
 82 |      * fair, same-effort comparison rather than one run racing
 83 |      * ahead of the other. Each call does a small, bounded amount
 84 |      * of work and returns, so the FX Application Thread stays free
 85 |      * to process input and repaint between steps.
 86 |      */
 87 |     private void stepEvolution(
 88 |             MainWindow window,
 89 |             EvolutionRunner biasedRunner,
 90 |             EvolutionRunner randomRunner,
 91 |             FitnessLogger logger
 92 |     ) {
 93 | 
 94 |         boolean biasedMore = biasedRunner.step();
 95 |         boolean randomMore = randomRunner.step();
 96 | 
 97 |         window.updateBiasedPainting(
 98 |                 biasedRunner.getPreviewImage(), biasedRunner.getBestFitness());
 99 | 
100 |         window.updateRandomPainting(
101 |                 randomRunner.getPreviewImage(), randomRunner.getBestFitness());
102 | 
103 |         if (biasedMore || randomMore) {
104 |             Platform.runLater(() ->
105 |                     stepEvolution(window, biasedRunner, randomRunner, logger));
106 |             return;
107 |         }
108 | 
109 |         logger.close();
110 | 
111 |         window.getControlPanel().getStartButton().setDisable(false);
112 | 
113 |         window.getControlPanel().getStatusLabel().setText(
114 |                 "Done. Fitness log written to "
115 |                 + "fitness_log_init_comparison.csv");
116 |     }
117 | 
118 |     public static void main(String[] args) {
119 |         launch(args);
120 |     }
```
- **L76–86 Javadoc:** "Advances both runs by one step each, renders each one's current best onto its own live painting pane, then reschedules itself via `Platform.runLater`. Stepping both runners once per call keeps them at the same generation count throughout, so the two live panes are always showing a fair, same-effort comparison … Each call does a small, bounded amount of work and returns, so the FX Application Thread stays free to process input and repaint between steps."
- **L94–95** `biasedMore = biasedRunner.step(); randomMore = randomRunner.step();` — one generation each.
- **L97–101** push each run's `getPreviewImage()` (full-detail render) and `getBestFitness()` to the matching pane.
- **L103–107** if either has more work: `Platform.runLater(() -> stepEvolution(...))` — **enqueue** the next step on the FX event queue and `return`. This is **not recursion that grows the stack**: the call returns immediately; the *event loop* later invokes the lambda. Between steps JavaFX can repaint the images and handle mouse/keyboard input.
- **L109** otherwise close the logger, **L111** re-enable Start, **L113–115** status message "Done. Fitness log written to…".
- **L118–120** `public static void main(String[] args) { launch(args); }` — the Java entry point; `launch` starts the JavaFX runtime which then calls `start`.

**Why not a `while` loop?** A loop on the FX thread would freeze the window (no repaint, no input) until it finished — and it effectively never finishes. **Why not a background thread?** The *full-detail* renders and `Canvas.snapshot` must run on the FX thread, and the UI updates must too; a worker thread would need constant hand-offs. Stepping on the FX thread is simplest; the parallelism is *inside* each generation (the parallel streams). The trade-off: the UI is only responsive *between* generations, and a generation can take noticeable time.

---

# 2. `HeadlessRunner.java` (162 lines) — no window, batch runs

## 2.1 Purpose and arguments

```java
// app/HeadlessRunner.java  (lines 1-50)
 1 | package src.app;
 2 | 
 3 | import java.awt.image.BufferedImage;
 4 | import java.io.File;
 5 | import java.io.IOException;
 6 | import java.util.concurrent.CountDownLatch;
 7 | 
 8 | import javax.imageio.ImageIO;
 9 | 
10 | import javafx.application.Platform;
11 | import javafx.scene.image.Image;
12 | import javafx.scene.image.PixelReader;
13 | 
14 | import src.image.TargetImageSampler;
15 | import src.model.InitMode;
16 | import src.util.FitnessLogger;
17 | 
18 | /**
19 |  * Window-free driver for EvolutionRunner: runs a fixed number of
20 |  * generations against a target image and saves the current best
21 |  * painting to a PNG. Exists for batch/scripted runs where the
22 |  * GUI's Start-button-driven Main isn't practical (e.g. a bounded
23 |  * test run, or a long unattended run kicked off from a script).
24 |  *
25 |  * Args: [generations] [targetImagePath] [outputPngPath] [initMode]
26 |  * All optional; defaults match Main's hardcoded target/canvas
27 |  * size. initMode is "biased" (default, target-informed) or
28 |  * "random" (see InitMode) - lets a batch run reproduce either side
29 |  * of Main's live biased-vs-random comparison without the GUI.
30 |  */
31 | public class HeadlessRunner {
32 | 
33 |     private static final double CANVAS_WIDTH = 800;
34 |     private static final double CANVAS_HEIGHT = 600;
35 | 
36 |     private static final String DEFAULT_TARGET =
37 |             "file:C:/Users/matlo/Downloads/imaget.jpg";
38 | 
39 |     public static void main(String[] args) throws Exception {
40 | 
41 |         int generations = args.length > 0
42 |                 ? Integer.parseInt(args[0]) : 500_000;
43 | 
44 |         String targetPath = args.length > 1 ? args[1] : DEFAULT_TARGET;
45 | 
46 |         String outputPath = args.length > 2 ? args[2] : "output.png";
47 | 
48 |         InitMode initMode = args.length > 3 && args[3].equalsIgnoreCase("random")
49 |                 ? InitMode.RANDOM : InitMode.TARGET_INFORMED;
50 | 
```
- **L18–30 Javadoc:** a "window-free driver for EvolutionRunner: runs a fixed number of generations against a target image and saves the current best painting to a PNG" for "batch/scripted runs". Args: `[generations] [targetImagePath] [outputPngPath] [initMode]`, all optional; `initMode` is `"biased"` (default) or `"random"`.
- **L33–34** canvas size; **L36–37** default target (same hard-coded file as `Main`).
- **L39** `public static void main(String[] args) throws Exception` — its own entry point (run via `java src.app.HeadlessRunner`).
- **L41–42** `generations` = `args[0]` or **500,000** by default. (500,000 generations = 25,000 stages.)
- **L44** target path; **L46** output PNG (default `output.png`).
- **L48–49** `initMode = (args.length > 3 && args[3].equalsIgnoreCase("random")) ? RANDOM : TARGET_INFORMED` — the ternary operator; anything other than "random" gives informed.

## 2.2 Starting JavaFX without a window

```java
// app/HeadlessRunner.java  (lines 51-74)
51 |         CountDownLatch toolkitReady = new CountDownLatch(1);
52 |         Platform.startup(toolkitReady::countDown);
53 |         toolkitReady.await();
54 | 
55 |         CountDownLatch done = new CountDownLatch(1);
56 |         Exception[] failure = new Exception[1];
57 | 
58 |         Platform.runLater(() -> {
59 |             try {
60 |                 run(generations, targetPath, outputPath, initMode);
61 |             } catch (Exception e) {
62 |                 failure[0] = e;
63 |             } finally {
64 |                 done.countDown();
65 |             }
66 |         });
67 | 
68 |         done.await();
69 |         Platform.exit();
70 | 
71 |         if (failure[0] != null) {
72 |             throw failure[0];
73 |         }
74 |     }
```
- **L51–53** `CountDownLatch toolkitReady = new CountDownLatch(1); Platform.startup(toolkitReady::countDown); toolkitReady.await();`
  - `Platform.startup(Runnable)` starts the **JavaFX toolkit** (and creates the FX Application Thread) *without* an `Application` subclass or a window.
  - `toolkitReady::countDown` is a **method reference** used as the Runnable executed once the toolkit is up.
  - `CountDownLatch(1)` is a one-shot gate: `await()` blocks the main thread until `countDown()` has been called once → "wait until JavaFX is ready".
- **L55–56** `done` latch + `Exception[] failure = new Exception[1]` — a **one-element array used as a mutable box**: a lambda may only capture *effectively final* variables, so you can't assign to a plain local from inside it; but you can modify an array element.
- **L58–66** `Platform.runLater(() -> { try { run(...) } catch (Exception e) { failure[0] = e; } finally { done.countDown(); } })` — run the real work **on the FX thread** (needed because stage-boundary renders use `Canvas.snapshot`), record any exception, always release the latch.
- **L68** `done.await()` — main thread waits for completion. **L69** `Platform.exit()` — shut JavaFX down. **L71–73** rethrow any failure on the main thread.

## 2.3 The actual run

```java
// app/HeadlessRunner.java  (lines 76-134)
 76 |     /**
 77 |      * Runs on the FX Application Thread (started via Platform.runLater)
 78 |      * because EvolutionRunner's stage-boundary renders use a JavaFX
 79 |      * Canvas snapshot, which requires that thread.
 80 |      */
 81 |     private static void run(
 82 |             int generations,
 83 |             String targetPath,
 84 |             String outputPath,
 85 |             InitMode initMode
 86 |     ) throws IOException {
 87 | 
 88 |         Image targetImage = new Image(
 89 |                 targetPath, CANVAS_WIDTH, CANVAS_HEIGHT, false, true);
 90 | 
 91 |         TargetImageSampler targetSampler = new TargetImageSampler(
 92 |                 targetImage, (int) CANVAS_WIDTH, (int) CANVAS_HEIGHT);
 93 | 
 94 |         String runLabel = initMode == InitMode.RANDOM ? "random" : "biased";
 95 | 
 96 |         FitnessLogger logger =
 97 |                 new FitnessLogger("fitness_log_" + runLabel + ".csv");
 98 | 
 99 |         EvolutionRunner runner = new EvolutionRunner(
100 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, null, 0.0,
101 |                 initMode, runLabel, logger);
102 | 
103 |         long startMillis = System.currentTimeMillis();
104 | 
105 |         int generation = 0;
106 | 
107 |         for (; generation < generations; generation++) {
108 | 
109 |             if (!runner.step()) {
110 |                 System.out.println(
111 |                         "Perfect match reached at generation "
112 |                         + generation + "; stopping early.");
113 |                 break;
114 |             }
115 | 
116 |             if (generation % 50 == 0) {
117 | 
118 |                 long elapsedSec =
119 |                         (System.currentTimeMillis() - startMillis) / 1000;
120 | 
121 |                 System.out.println(
122 |                         "Generation " + generation
123 |                         + " (" + elapsedSec + "s elapsed)");
124 |             }
125 |         }
126 | 
127 |         saveImage(runner.getPreviewImage(), outputPath);
128 | 
129 |         logger.close();
130 | 
131 |         System.out.println(
132 |                 "Ran " + generation + " generation(s). Saved best-so-far"
133 |                 + " painting to " + outputPath);
134 |     }
```
- **L88–89** load the target at 800×600. **L91–92** build the sampler.
- **L94** `runLabel = "random"` or `"biased"`.
- **L96–97** `new FitnessLogger("fitness_log_" + runLabel + ".csv")` — separate CSV per mode.
- **L99–101** `new EvolutionRunner(sampler, 800, 600, null /*no ROI*/, 0.0 /*no painterly*/, initMode, runLabel, logger)` — so headless runs measure **pure accuracy** (slider 0, no ROI).
- **L103** start time. **L105–125** loop `generation = 0 … generations−1`:
  - **L109–114** `if (!runner.step())` → perfect match → print and `break`.
  - **L116–123** every **50** generations print progress with elapsed seconds.
- **L127** `saveImage(runner.getPreviewImage(), outputPath)` — render the current best in full detail and save as PNG.
- **L129** close the logger. **L131–133** final message.

## 2.4 Saving a PNG without `javafx-swing`

```java
// app/HeadlessRunner.java  (lines 136-162)
136 |     /**
137 |      * Manual JavaFX Image -> BufferedImage -> PNG path, since this
138 |      * project only depends on javafx-controls (no javafx-swing, so
139 |      * SwingFXUtils isn't available).
140 |      */
141 |     private static void saveImage(
142 |             Image image,
143 |             String outputPath
144 |     ) throws IOException {
145 | 
146 |         int width = (int) Math.round(image.getWidth());
147 |         int height = (int) Math.round(image.getHeight());
148 | 
149 |         BufferedImage buffered = new BufferedImage(
150 |                 width, height, BufferedImage.TYPE_INT_RGB);
151 | 
152 |         PixelReader reader = image.getPixelReader();
153 | 
154 |         for (int y = 0; y < height; y++) {
155 |             for (int x = 0; x < width; x++) {
156 |                 buffered.setRGB(x, y, reader.getArgb(x, y));
157 |             }
158 |         }
159 | 
160 |         ImageIO.write(buffered, "png", new File(outputPath));
161 |     }
162 | }
```
- **L136–140 Javadoc:** "Manual JavaFX Image → BufferedImage → PNG path, since this project only depends on javafx-controls (no javafx-swing, so SwingFXUtils isn't available)."
- **L146–147** width/height (`Math.round` → int).
- **L149–150** new `BufferedImage` (`TYPE_INT_RGB`).
- **L152–158** copy every pixel with `reader.getArgb(x, y)` → `buffered.setRGB(x, y, argb)`.
- **L160** `ImageIO.write(buffered, "png", new File(outputPath))` — standard Java image writer.

---

## Likely questions
- *What is `Platform.runLater`?* Schedules a Runnable to run later on the JavaFX Application Thread — the only thread allowed to touch the scene graph and (here) `Canvas.snapshot`.
- *Why does `Main` step both runs in lock-step?* Fair, same-effort visual and numerical comparison.
- *Why are the two runners comparable?* Same target, same seed (hence same brush and RNG stream start), same stage schedule, same mutation controller; only `InitMode` differs. (Remember the nuance: angle/colour *mutation* is target-anchored in both.)
- *Why does `HeadlessRunner` exist?* Long unattended runs and reproducible batch experiments without a GUI.
- *How would you make the image path configurable?* Command-line arg (already done in `HeadlessRunner`) or a `FileChooser` in the UI.
