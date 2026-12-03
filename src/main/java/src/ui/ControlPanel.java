package src.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;

/**
 * Sidebar controls: ROI brush size, mask clearing, starting the
 * evolution run, and a status readout.
 */
public class ControlPanel extends VBox {

    private final Button loadImageButton;
    private final Slider brushSizeSlider;
    private final Button clearMaskButton;
    private final Slider styleSlider;
    private final Button startButton;
    private final Label statusLabel;

    public ControlPanel() {

        setSpacing(10);
        setPadding(new Insets(10));
        setPrefWidth(220);

        loadImageButton = new Button("Load Image...");

        Label brushLabel = new Label("ROI brush size");

        brushSizeSlider = new Slider(5, 60, 25);
        brushSizeSlider.setShowTickLabels(true);

        clearMaskButton = new Button("Clear Mask");

        Label styleLabel = new Label("Faithful ↔ Painterly");

        styleSlider = new Slider(0, 1, 0);
        styleSlider.setShowTickLabels(false);

        startButton = new Button("Start Evolution");
        startButton.setDisable(true);

        statusLabel = new Label(
                "Load a target image first. Then paint over the regions you want the GA to "
                + "focus on, then press Start. Unpainted areas "
                + "still get evolved, just with lower priority. "
                + "The style slider trades pixel accuracy for "
                + "fewer, bigger, more curved strokes."
        );
        statusLabel.setWrapText(true);

        getChildren().addAll(
                loadImageButton,
                brushLabel,
                brushSizeSlider,
                clearMaskButton,
                styleLabel,
                styleSlider,
                startButton,
                statusLabel
        );
    }

    public Button getLoadImageButton() {
        return loadImageButton;
    }

    public Slider getBrushSizeSlider() {
        return brushSizeSlider;
    }

    /**
     * 0 = pure pixel-accuracy fitness (the original behaviour), 1
     * = fully weighted toward "painterly" traits (fewer, longer,
     * more curved strokes) alongside accuracy. See
     * PyramidFitness's painterlyWeight.
     */
    public Slider getStyleSlider() {
        return styleSlider;
    }

    public Button getClearMaskButton() {
        return clearMaskButton;
    }

    public Button getStartButton() {
        return startButton;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }
}
