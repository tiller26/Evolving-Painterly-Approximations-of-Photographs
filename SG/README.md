# Study Guide — Evolutionary Art (GA Painter)

Everything you need to understand, explain and defend the project.

* `pdf/`      — printable PDFs (one per topic + `ALL_COMPLETE_STUDY_GUIDE.pdf`)
* `markdown/` — the same content as Markdown (read in VS Code, `Ctrl+Shift+V`)
* `_authoring/` + `build.py` — sources; `python Study_Guide/build.py` regenerates `markdown/` and `pdf/`.
  Code excerpts are pulled live from `src/main/java/src`, so they always match the real files.

## Study order
| # | File | Topic |
|---|------|-------|
| 0 | 00_Learning_Roadmap | **Start here** – order, schedule, pitch |
| 1 | 01_Project_Idea_and_Theory | Problem, GA theory, image-processing theory, results |
| 2 | 02_Architecture_and_Data_Flow | Packages, flow of one generation/stage, threading |
| 3 | 03_Algorithm_and_Data_Structure_Choices | Every "why" + limitations |
| 4 | 10_Model_Package | Bristle, Brush, BrushStroke, Individual, Population, InitMode, StrokeFactory |
| 5 | 11_Image_TargetImageSampler | Sobel flow field, colour sampling |
| 6 | 12_Rendering_Package | BrushRenderer, CanvasRenderer, FastCanvasRenderer |
| 7 | 13_Fitness_Package | PixelFitness, PyramidFitness |
| 8 | 14_Evolution_Operators | Selection, crossover, mutation |
| 9 | 15_EvolutionEngine | The GA loop, elitism, parallelism |
| 10 | 16_EvolutionRunner | Stages, adaptation, controller |
| 11 | 17_App_Main_and_HeadlessRunner | Entry points, threading with JavaFX |
| 12 | 18_UI_and_Util | Window, ROI mask, CSV logger |
| 13 | 19_Build_pom | Maven, running, demo script |
| 14 | 90_Q_and_A_Bank | 60 likely questions with answers |
| 15 | 91_Glossary_Formulas_Parameters | Reference sheet |
