package src.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;

/**
 * The application's window. Shows the target image (with a
 * paintable ROI overlay before evolution starts, dragging the
 * mouse to mark regions the GA should prioritize) side by side
 * with two live views of the painting as it evolves: one seeded
 * with target-informed strokes ("biased" init), one seeded fully
 * at random ("random" init), stepped in lockstep so their
 * convergence can be compared visually as both runs progress.
 */
public class MainWindow {

    private final double canvasWidth;
    private final double canvasHeight;

    private final Canvas maskCanvas;
    private final ImageView targetView;
    private final StackPane targetStack;
    private final ImageView liveViewBiased;
    private final ImageView liveViewRandom;
    private final Label fitnessLabelBiased;
    private final Label fitnessLabelRandom;
    private final ControlPanel controlPanel;

    private final Stage stage;

    private double brushRadius = 25;

    public MainWindow(
            Stage stage,
            double canvasWidth,
            double canvasHeight
    ) {

        this.stage = stage;
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;

        this.controlPanel = new ControlPanel();

        this.targetView = new ImageView();
        targetView.setFitWidth(canvasWidth);
        targetView.setFitHeight(canvasHeight);
        targetView.setPreserveRatio(false);

        this.maskCanvas = new Canvas(canvasWidth, canvasHeight);
        clearMask();

        maskCanvas.setOnMouseDragged(this::paintAt);
        maskCanvas.setOnMousePressed(this::paintAt);

        controlPanel.getBrushSizeSlider().valueProperty().addListener((obs, oldVal, newVal) -> brushRadius = newVal.doubleValue());

        controlPanel.getClearMaskButton().setOnAction(event -> clearMask());

        this.targetStack = new StackPane(targetView, maskCanvas);

        /*
         * Canvas has no fitWidth/fitHeight like ImageView, so it's
         * scaled to fit via a transform instead. Wrapped in a
         * Group (rather than scaling targetStack directly inside
         * leftPane) because a Group's own layout bounds are
         * computed from its children's *transformed* bounds, so
         * the surrounding VBox/HBox lay out around the scaled-down
         * size instead of the original 1:1 canvas size.
         */
        Group targetGroup = new Group(targetStack);

        this.liveViewBiased = new ImageView();
        liveViewBiased.setPreserveRatio(false);

        this.liveViewRandom = new ImageView();
        liveViewRandom.setPreserveRatio(false);

        this.fitnessLabelBiased = new Label("fitness: -");
        this.fitnessLabelRandom = new Label("fitness: -");

        StackPane liveStackBiased = new StackPane(liveViewBiased);
        liveStackBiased.setStyle("-fx-background-color: #1e1e1e;");

        StackPane liveStackRandom = new StackPane(liveViewRandom);
        liveStackRandom.setStyle("-fx-background-color: #1e1e1e;");

        VBox leftPane = new VBox(8, new Label("Target"), targetGroup);
        leftPane.setAlignment(Pos.CENTER);

        VBox middlePane = new VBox(8, new Label("Biased Init (target-informed)"), liveStackBiased, fitnessLabelBiased);
        middlePane.setAlignment(Pos.CENTER);

        VBox rightPane = new VBox(8, new Label("Random Init"), liveStackRandom, fitnessLabelRandom);
        rightPane.setAlignment(Pos.CENTER);

        HBox imagesRow = new HBox(30, leftPane, middlePane, rightPane);
        imagesRow.setAlignment(Pos.CENTER);
        imagesRow.setPadding(new Insets(20));

        BorderPane root = new BorderPane();
        root.setCenter(imagesRow);
        root.setRight(controlPanel);

        Scene scene = new Scene(root);

        scene.widthProperty().addListener((obs, oldVal, newVal) -> applyResponsiveSizing(newVal.doubleValue(), scene.getHeight()));

        scene.heightProperty().addListener((obs, oldVal, newVal) -> applyResponsiveSizing(scene.getWidth(), newVal.doubleValue()));

        stage.setTitle("Evolutionary Art");
        stage.setScene(scene);
        stage.setMaximized(true);

        applyResponsiveSizing(scene.getWidth(), scene.getHeight());
    }

    /**
     * Sizes the target pane and both live-painting panes so all
     * three, plus the control panel, fit side by side within the
     * current window instead of the fixed 800x600-per-pane layout
     * overflowing it. Keeps each pane at the canvas's 4:3 aspect
     * ratio and never scales up past the canvas's native
     * resolution (only down), so a maximized window doesn't
     * upscale the painting into blurriness.
     */
    private void applyResponsiveSizing(double sceneWidth, double sceneHeight) {

        if (sceneWidth <= 0 || sceneHeight <= 0) {
            return;
        }

        double paneCount = 3;
        double paneSpacing = 30;
        double rowHorizontalPadding = 40;

        double availableWidth = sceneWidth - controlPanel.getPrefWidth() - rowHorizontalPadding - paneSpacing * (paneCount - 1);

        // Title label + fitness label + VBox spacing above/below
        // each pane's image.
        double perPaneChromeHeight = 70;
        double rowVerticalPadding = 40;

        double availableHeight = sceneHeight - rowVerticalPadding - perPaneChromeHeight;

        double aspect = canvasHeight / canvasWidth;

        double paneWidth = Math.min(availableWidth / paneCount, availableHeight / aspect);

        // Never smaller than a usable minimum, never upscaled
        // past the canvas's native resolution.
        paneWidth = Math.max(120, Math.min(paneWidth, canvasWidth));

        double paneHeight = paneWidth * aspect;

        targetStack.setScaleX(paneWidth / canvasWidth);
        targetStack.setScaleY(paneHeight / canvasHeight);

        liveViewBiased.setFitWidth(paneWidth);
        liveViewBiased.setFitHeight(paneHeight);

        liveViewRandom.setFitWidth(paneWidth);
        liveViewRandom.setFitHeight(paneHeight);
    }

    private void paintAt(MouseEvent event) {

        GraphicsContext gc = maskCanvas.getGraphicsContext2D();

        gc.setFill(Color.color(1.0, 0.2, 0.2, 0.15));

        gc.fillOval(event.getX() - brushRadius, event.getY() - brushRadius, brushRadius * 2, brushRadius * 2);
    }

    private void clearMask() {

        GraphicsContext gc = maskCanvas.getGraphicsContext2D();

        gc.clearRect(0, 0, canvasWidth, canvasHeight);
    }

    /**
     * Reads the painted overlay's accumulated alpha as a
     * per-pixel fitness weight: 1.0 where untouched, higher
     * where the user painted more (repeated brushing stacks the
     * translucent fill, so weight there increases gradually up
     * to a cap).
     */
    public double[][] extractRoiWeight() {

        WritableImage snapshot = new WritableImage((int) canvasWidth, (int) canvasHeight);

        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);

        maskCanvas.snapshot(params, snapshot);

        PixelReader reader = snapshot.getPixelReader();

        double[][] weight = new double[(int) canvasHeight][(int) canvasWidth];

        for (int y = 0; y < canvasHeight; y++) {
            for (int x = 0; x < canvasWidth; x++) {

                double alpha = reader.getColor(x, y).getOpacity();

                weight[y][x] = 1.0 + alpha * 4.0;
            }
        }

        return weight;
    }

    /**
     * Shows a newly chosen target image, and resets everything that
     * belonged to the previous one (painted ROI mask, live panes).
     */
    public void setTargetImage(Image image) {
        targetView.setImage(image);
        clearMask();
        liveViewBiased.setImage(null);
        liveViewRandom.setImage(null);
        fitnessLabelBiased.setText("fitness: -");
        fitnessLabelRandom.setText("fitness: -");
    }

    /**
     * Opens a file chooser and returns the picked image file, or
     * null if the user cancelled.
     */
    public File chooseImageFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose target image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter( "Images", "*.jpg", "*.jpeg", "*.png", "*.bmp", "*.gif"));
        return chooser.showOpenDialog(stage);
    }

    public ControlPanel getControlPanel() {
        return controlPanel;
    }

    /**
     * Pushes the current best-so-far (or the final result) of the
     * target-informed ("biased" init) run into its live pane.
     */
    public void updateBiasedPainting(Image image, double fitness) {
        liveViewBiased.setImage(image);
        fitnessLabelBiased.setText(String.format("fitness: %.4f", fitness));
    }

    /**
     * Pushes the current best-so-far (or the final result) of the
     * fully-random-init run into its live pane.
     */
    public void updateRandomPainting(Image image, double fitness) {
        liveViewRandom.setImage(image);
        fitnessLabelRandom.setText(String.format("fitness: %.4f", fitness));
    }

    public void show() {
        stage.show();
    }
}
