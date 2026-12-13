package draw;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

public class GeometryApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        DrawingCanvas canvas = new DrawingCanvas(760, 500);

        Button addCircleBtn = new Button("Круг");
        addCircleBtn.setOnAction(e -> canvas.addRandomCircle());

        Button addRectBtn = new Button("Прямоугольник");
        addRectBtn.setOnAction(e -> canvas.addRandomRectangle());

        Button clearBtn = new Button("Очистить");
        clearBtn.setOnAction(e -> canvas.clearAll());

        HBox controls = new HBox(10, addCircleBtn, addRectBtn, clearBtn);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(10));

        BorderPane root = new BorderPane();
        root.setTop(controls);
        root.setCenter(canvas);
        BorderPane.setMargin(canvas, new Insets(0, 10, 10, 10));

        Scene scene = new Scene(root);
        primaryStage.setTitle("Geometry2D");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}