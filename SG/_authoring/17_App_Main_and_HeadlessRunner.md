# 17 — Walkthrough: entry points (`app/Main.java`, `app/HeadlessRunner.java`)

(`EvolutionRunner`, the third file in `app`, has its own walkthrough: file 16.)

**Role:** start the program, load the target image, build the UI or run without one, and drive `EvolutionRunner.step()`.

**Theory you need:** JavaFX application lifecycle, the JavaFX Application Thread, `Platform.runLater`, `CountDownLatch`, lambdas, method references.

---

# 1. `Main.java` (121 lines) — the GUI application

## 1.1 Class and `start`

@@CODE app/Main.java 1-43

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

@@CODE app/Main.java 45-74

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

@@CODE app/Main.java 76-120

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

@@CODE app/HeadlessRunner.java 1-50

- **L18–30 Javadoc:** a "window-free driver for EvolutionRunner: runs a fixed number of generations against a target image and saves the current best painting to a PNG" for "batch/scripted runs". Args: `[generations] [targetImagePath] [outputPngPath] [initMode]`, all optional; `initMode` is `"biased"` (default) or `"random"`.
- **L33–34** canvas size; **L36–37** default target (same hard-coded file as `Main`).
- **L39** `public static void main(String[] args) throws Exception` — its own entry point (run via `java src.app.HeadlessRunner`).
- **L41–42** `generations` = `args[0]` or **500,000** by default. (500,000 generations = 25,000 stages.)
- **L44** target path; **L46** output PNG (default `output.png`).
- **L48–49** `initMode = (args.length > 3 && args[3].equalsIgnoreCase("random")) ? RANDOM : TARGET_INFORMED` — the ternary operator; anything other than "random" gives informed.

## 2.2 Starting JavaFX without a window

@@CODE app/HeadlessRunner.java 51-74

- **L51–53** `CountDownLatch toolkitReady = new CountDownLatch(1); Platform.startup(toolkitReady::countDown); toolkitReady.await();`
  - `Platform.startup(Runnable)` starts the **JavaFX toolkit** (and creates the FX Application Thread) *without* an `Application` subclass or a window.
  - `toolkitReady::countDown` is a **method reference** used as the Runnable executed once the toolkit is up.
  - `CountDownLatch(1)` is a one-shot gate: `await()` blocks the main thread until `countDown()` has been called once → "wait until JavaFX is ready".
- **L55–56** `done` latch + `Exception[] failure = new Exception[1]` — a **one-element array used as a mutable box**: a lambda may only capture *effectively final* variables, so you can't assign to a plain local from inside it; but you can modify an array element.
- **L58–66** `Platform.runLater(() -> { try { run(...) } catch (Exception e) { failure[0] = e; } finally { done.countDown(); } })` — run the real work **on the FX thread** (needed because stage-boundary renders use `Canvas.snapshot`), record any exception, always release the latch.
- **L68** `done.await()` — main thread waits for completion. **L69** `Platform.exit()` — shut JavaFX down. **L71–73** rethrow any failure on the main thread.

## 2.3 The actual run

@@CODE app/HeadlessRunner.java 76-134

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

@@CODE app/HeadlessRunner.java 136-162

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
