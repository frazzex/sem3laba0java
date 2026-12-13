package draw;

import geometry2d.Circle;
import geometry2d.Rectangle;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class DrawingCanvas extends Canvas {

    private final List<DrawableFigure> figures = new ArrayList<>();
    private DrawableFigure draggedFigure = null;
    private double lastMouseX;
    private double lastMouseY;

    public DrawingCanvas(double width, double height) {
        super(width, height);
        setOnMousePressed(this::handleMousePressed);
        setOnMouseDragged(this::handleMouseDragged);
        setOnMouseReleased(this::handleMouseReleased);
        redraw();
    }

    public void addRandomCircle() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double radius = rnd.nextDouble(20, 65);
        double diameter = radius * 2;
        double maxX = Math.max(1, getWidth() - diameter);
        double maxY = Math.max(1, getHeight() - diameter);
        double x = rnd.nextDouble(0, maxX);
        double y = rnd.nextDouble(0, maxY);

        Circle circle = new Circle(radius);
        figures.add(new DrawableFigure(circle, x, y, randomColor()));
        redraw();
    }

    public void addRandomRectangle() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double width = rnd.nextDouble(40, 130);
        double height = rnd.nextDouble(40, 130);
        double maxX = Math.max(1, getWidth() - width);
        double maxY = Math.max(1, getHeight() - height);
        double x = rnd.nextDouble(0, maxX);
        double y = rnd.nextDouble(0, maxY);

        Rectangle rectangle = new Rectangle(width, height);
        figures.add(new DrawableFigure(rectangle, x, y, randomColor()));
        redraw();
    }

    public void clearAll() {
        figures.clear();
        draggedFigure = null;
        redraw();
    }

    private void handleMousePressed(MouseEvent event) {
        DrawableFigure target = findTopFigureAt(event.getX(), event.getY());
        if (target == null) {
            return;
        }

        if (event.getButton() == MouseButton.PRIMARY) {
            figures.remove(target);
            figures.add(target);
            draggedFigure = target;
            lastMouseX = event.getX();
            lastMouseY = event.getY();
            redraw();
        } else if (event.getButton() == MouseButton.SECONDARY) {
            target.setColor(randomColor());
            redraw();
        }
    }

    private void handleMouseDragged(MouseEvent event) {
        if (draggedFigure == null || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        double dx = event.getX() - lastMouseX;
        double dy = event.getY() - lastMouseY;
        draggedFigure.moveBy(dx, dy);
        lastMouseX = event.getX();
        lastMouseY = event.getY();
        redraw();
    }

    private void handleMouseReleased(MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY) {
            draggedFigure = null;
        }
    }

    private DrawableFigure findTopFigureAt(double x, double y) {
        for (int i = figures.size() - 1; i >= 0; i--) {
            DrawableFigure figure = figures.get(i);
            if (figure.contains(x, y)) {
                return figure;
            }
        }
        return null;
    }

    private Color randomColor() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        return Color.color(rnd.nextDouble(), rnd.nextDouble(), rnd.nextDouble());
    }

    public void redraw() {
        GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, getWidth(), getHeight());

        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(1);
        gc.strokeRect(0, 0, getWidth(), getHeight());

        for (DrawableFigure figure : figures) {
            figure.draw(gc);
        }
    }
}