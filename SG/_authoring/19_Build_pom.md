# 19 — Build and run: `pom.xml`, folders, how to launch

## 1. `pom.xml` explained

```xml
<groupId>za.ac.uj.honours</groupId>           <!-- reverse-domain group id (University of Johannesburg, Honours) -->
<artifactId>evolving-art-algorithm</artifactId>
<version>1.0-SNAPSHOT</version>               <!-- SNAPSHOT = in development -->

<properties>
    <maven.compiler.release>21</maven.compiler.release>   <!-- compile for Java 21 -->
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <javafx.version>21.0.4</javafx.version>
</properties>

<dependencies>
    <dependency>                                           <!-- the ONLY external library -->
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-controls</artifactId>          <!-- brings javafx-graphics + javafx-base transitively -->
        <version>${javafx.version}</version>
    </dependency>
</dependencies>

<build><plugins><plugin>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-maven-plugin</artifactId>
    <version>0.0.8</version>
    <configuration><mainClass>src.app.Main</mainClass></configuration>   <!-- `mvn javafx:run` launches Main -->
</plugin></plugins></build>
```

- **Maven** = build tool: downloads dependencies, compiles, packages.
- **Only `javafx-controls`** is required. That is why `FastCanvasRenderer` and `HeadlessRunner` hand-write the JavaFX↔`BufferedImage` pixel copy instead of using `SwingFXUtils` (which needs `javafx-swing`).
- **Package name `src`**: the code's packages start with `src.` (`src.app`, `src.model` …) because the source folder `src/main/java/src/…` was used as the package root. Unusual, but legal; the main class is therefore `src.app.Main`.

## 2. Folder map of the project directory

| Path | What it is |
|---|---|
| `src/main/java/src/**` | All source code (27 files) |
| `pom.xml` | Maven build |
| `target/`, `bin/` | Compiled classes (build outputs, safe to ignore) |
| `cp.txt` | A saved Java classpath (list of JavaFX jars in `~/.m2`) used for manual `java -cp` launches |
| `.vscode/launch.json`, `settings.json` | VS Code run configuration |
| `fitness_log.csv` | Older log from an earlier version of the pipeline (labels `GA-stageN`, ~255 stages, 5,086 generations) |
| `fitness_log_init_comparison.csv` | **Main experimental data**: biased vs random, 29,865 generations each |
| `hs_err_pid37204.log` | JVM crash report: *Out of Memory Error* — the crash that motivated buffer reuse |

## 3. How to run

**GUI (the live biased-vs-random comparison):**
```
mvn javafx:run
```
Paint the ROI if desired, set the style slider, press **Start Evolution**.

**From VS Code:** the *"Launch Main"* configuration in `.vscode/launch.json` runs `src.app.Main` with `--module-path` pointing at the JavaFX 21.0.4 jars in `~/.m2` and `--add-modules javafx.base,javafx.controls,javafx.graphics` (JavaFX is not bundled with the JDK, so it must be put on the module path explicitly). `settings.json` gives the Java language server `-Xmx4G`.

**Headless (batch run):**
```
java -cp <classpath from cp.txt>;target/classes src.app.HeadlessRunner 2000 file:C:/path/image.jpg out.png biased
```
(args: generations, image URL, output PNG, `biased`|`random`).

> Before presenting: confirm the hard-coded image path `C:/Users/matlo/Downloads/imaget.jpg` exists on the machine you'll demo on (`Main.java` line 22 and `HeadlessRunner.java` line 37).

## 4. Suggested live-demo script (3–4 minutes)

1. Show the window: target (left), biased (middle), random (right).
2. **Paint a few dabs** over a region of interest (e.g. a face) → "this raises fitness weight there up to 5×".
3. Leave the slider at 0 (faithful) and press **Start**.
4. Narrate while it runs: "each step is one GA generation; both runs advance in lock-step".
5. Point at the fitness labels: informed pulls ahead early and the gap persists.
6. After ~1–2 minutes, show a plot built from `fitness_log_init_comparison.csv` (biased ≈ 0.065 vs random ≈ 0.155 at the plateau).
7. Mention headless mode and parallel evaluation.
