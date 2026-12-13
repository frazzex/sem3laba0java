package draw;

import geometry2d.Circle;
import geometry2d.Figure;
import geometry2d.Rectangle;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class DrawableFigure {

    private final Figure figure;
    private double x;
    private double y;
    private Color color;

    public DrawableFigure(Figure figure, double x, double y, Color color) {
        this.figure = figure;
        this.x = x;
        this.y = y;
        this.color = color;
    }

    public Figure getFigure() {
        return figure;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void moveBy(double dx, double dy) {
        this.x += dx;
        this.y += dy;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public boolean contains(double px, double py) {
        if (figure instanceof Circle circle) {
            double r = circle.getRadius();
            double cx = x + r;
            double cy = y + r;
            double dx = px - cx;
            double dy = py - cy;
            return dx * dx + dy * dy <= r * r;
        }
        if (figure instanceof Rectangle rect) {
            return px >= x && px <= x + rect.getSideA()
                    && py >= y && py <= y + rect.getSideB();
        }
        return false;
    }

    public void draw(GraphicsContext gc) {
        gc.setFill(color);
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(1.5);

        if (figure instanceof Circle circle) {
            double diameter = circle.getRadius() * 2;
            gc.fillOval(x, y, diameter, diameter);
            gc.strokeOval(x, y, diameter, diameter);
        } else if (figure instanceof Rectangle rect) {
            gc.fillRect(x, y, rect.getSideA(), rect.getSideB());
            gc.strokeRect(x, y, rect.getSideA(), rect.getSideB());
        }
    }
}