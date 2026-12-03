package src.rendering;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import src.model.Bristle;
import src.model.Brush;
import src.model.BrushStroke;

import java.util.Random;

public class BrushRenderer {

    /**
     * Renders a brush stroke onto the canvas.
     *
     * The bristle jitter RNG is seeded from the stroke's own
     * seed gene, so the same genome always paints identically.
     */
    public void render(GraphicsContext gc, BrushStroke stroke) {

        Brush brush = stroke.getBrush();

        Random random = new Random(stroke.getSeed());

        gc.save();

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(stroke.getColor());

        for (Bristle bristle : brush.getBristles()) {

            renderBristle(
                    gc,
                    bristle,
                    stroke,
                    random
            );
        }

        gc.restore();
    }

    /**
     * Renders a stroke as a single thick line approximating the
     * whole brush's footprint, instead of every individual
     * bristle. Used during fitness evaluation, where thousands
     * of strokes are rendered per generation and per-bristle
     * fidelity doesn't affect the fitness ranking enough to be
     * worth its cost. The full render() above is still used for
     * displaying the final result.
     */
    public void renderProxy(GraphicsContext gc, BrushStroke stroke) {

        Brush brush = stroke.getBrush();

        double mainAngle = Math.toRadians(stroke.getAngle());

        double halfLength = stroke.getLength() / 2.0;

        double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
        double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;

        double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
        double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;

        double perpendicularX = -Math.sin(mainAngle);
        double perpendicularY = Math.cos(mainAngle);

        double bend = stroke.getCurvature() * stroke.getLength();

        double controlX = stroke.getX() + perpendicularX * bend;
        double controlY = stroke.getY() + perpendicularY * bend;

        double footprintWidth =
                brush.getBristleWidth()
                + brush.getBristles().size() * brush.getBristleSpacing();

        gc.save();

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(stroke.getColor());
        gc.setGlobalAlpha(stroke.getOpacity());
        gc.setLineWidth(footprintWidth);

        gc.beginPath();
        gc.moveTo(startX, startY);
        gc.quadraticCurveTo(controlX, controlY, endX, endY);
        gc.stroke();

        gc.restore();
    }

    /**
     * Renders one bristle travelling along the
     * complete stroke path.
     */
    private void renderBristle(GraphicsContext gc, Bristle bristle, BrushStroke stroke, Random random) {

        double mainAngle = Math.toRadians(stroke.getAngle());

        /*
         * Position of this bristle within
         * the brush head.
         */
        double perpendicularX = -Math.sin(mainAngle);

        double perpendicularY = Math.cos(mainAngle);

        double startX = stroke.getX() + perpendicularX * bristle.getOffsetX() + Math.cos(mainAngle) * bristle.getOffsetY();

        double startY = stroke.getY() + perpendicularY * bristle.getOffsetX() + Math.sin(mainAngle) * bristle.getOffsetY();

        /*
         * Individual bristles don't all travel
         * exactly the same distance.
         */
        double bristleLength = stroke.getLength() * (bristle.getLength() / 50.0);

        /*
         * Small random variation in direction.
         */
        double angleVariation = Math.toRadians( bristle.getAngle() );

        double finalAngle = mainAngle + angleVariation;

        /*
         * Draw the bristle as a sequence of
         * small connected paint deposits.
         */
        int segments = 80;

        double previousX = startX;
        double previousY = startY;

        for (int i = 1; i <= segments; i++) {

            double progress = (double) i / segments;

            /*
             * Add a small amount of irregularity
             * to the bristle path.
             */
            double jitter = Math.sin(progress * Math.PI * 3 + bristle.getOffsetX()) * 0.8;

            /*
             * The stroke's overall curvature: zero at both ends
             * and maximal at the midpoint, matching a quadratic
             * Bezier from the stroke's start to end whose control
             * point sits curvature*length off the straight line
             * (see BrushRenderer.renderProxy, which draws exactly
             * that curve). All bristles bow together since this
             * only depends on the stroke, not the bristle.
             */
            double bend = 2 * progress * (1 - progress) * stroke.getCurvature() * stroke.getLength();

            double currentX = startX + Math.cos(finalAngle) * bristleLength * progress + perpendicularX * (jitter + bend);

            double currentY = startY + Math.sin(finalAngle) * bristleLength * progress + perpendicularY * (jitter + bend);

            /*
             * Paint becomes slightly weaker toward
             * the end of the stroke.
             */
            double paintStrength = 1.0 - progress * 0.35;

            gc.setGlobalAlpha(stroke.getOpacity() * paintStrength);

            /*
             * Slight variation in bristle width.
             */
            double width = bristle.getWidth() * (0.8 + random.nextDouble() * 0.4);

            gc.setLineWidth(width);

            gc.strokeLine(previousX, previousY, currentX, currentY);

            previousX = currentX;
            previousY = currentY;
        }
    }
}