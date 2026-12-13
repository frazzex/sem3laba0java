package app;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {

    private final TextField display = new TextField("0");
    private final int MAX_DISPLAY_SIZE = 30;
    private final int WINDOW_WIDTH = 270;
    private final int WINDOW_HEIGHT = 360;

    private Double firstOperand = null;
    private String pendingOperator = null;
    private boolean startNewNumber = true;
    private boolean hasError = false;

    private void setZeroOnDisplay() {
        this.display.setText("0");
    }

    private void resetState() {
        firstOperand = null;
        pendingOperator = null;
        startNewNumber = true;
        hasError = false;
        setZeroOnDisplay();
    }

    private void showError(String message) {
        firstOperand = null;
        pendingOperator = null;
        startNewNumber = true;
        hasError = true;
        display.setText(message);
    }

    private boolean canAppendMore() {
        return display.getText().length() < MAX_DISPLAY_SIZE;
    }

    private void deleteLastChar() {
        if (hasError) {
            resetState();
            return;
        }
        if (startNewNumber) {
            setZeroOnDisplay();
            return;
        }
        String text = display.getText();
        if (text.length() <= 1 || (text.startsWith("-") && text.length() == 2)) {
            setZeroOnDisplay();
            startNewNumber = true;
            return;
        }
        display.setText(text.substring(0, text.length() - 1));
    }

    private void deleteAllChars() {
        resetState();
    }

    private void appendDigit(String digit) {
        if (hasError) {
            resetState();
        }
        if (startNewNumber) {
            if (!canAppendMore()) {
                return;
            }
            display.setText(digit);
            startNewNumber = false;
            return;
        }
        if ("0".equals(display.getText())) {
            display.setText(digit);
            return;
        }
        if ("-0".equals(display.getText())) {
            display.setText("-" + digit);
            return;
        }
        if (!canAppendMore()) {
            return;
        }
        display.setText(display.getText() + digit);
    }

    private void appendDot() {
        if (hasError) {
            resetState();
        }
        if (startNewNumber) {
            display.setText("0.");
            startNewNumber = false;
            return;
        }
        String current = display.getText();
        if (current.contains(".")) {
            return;
        }
        if (!canAppendMore()) {
            return;
        }
        if (current.isEmpty() || "-".equals(current)) {
            display.setText(current + "0.");
            return;
        }
        display.setText(current + ".");
    }

    private void handleOperator(String op) {
        if (hasError) {
            resetState();
        }
        String current = display.getText();

        if ("-".equals(op) && (startNewNumber || "0".equals(current) || current.isEmpty())) {
            if (firstOperand == null && pendingOperator == null) {
                display.setText("-");
                startNewNumber = false;
                return;
            }
            if (startNewNumber) {
                display.setText("-");
                startNewNumber = false;
                return;
            }
        }

        if ("-".equals(current) || ".".equals(current) || "-.".equals(current)) {
            return;
        }

        double currentValue;
        try {
            currentValue = Double.parseDouble(current);
        } catch (NumberFormatException ex) {
            showError("Ошибка ввода");
            return;
        }

        if (firstOperand == null) {
            firstOperand = currentValue;
        } else if (!startNewNumber && pendingOperator != null) {
            Double result = compute(firstOperand, currentValue, pendingOperator);
            if (result == null) {
                return;
            }
            firstOperand = result;
            display.setText(formatNumber(result));
        }

        pendingOperator = op;
        startNewNumber = true;
    }

    private void calculate() {
        if (hasError) {
            resetState();
            return;
        }
        if (firstOperand == null || pendingOperator == null) {
            return;
        }
        String current = display.getText();
        if ("-".equals(current) || ".".equals(current) || "-.".equals(current)) {
            return;
        }

        double secondOperand;
        try {
            secondOperand = Double.parseDouble(current);
        } catch (NumberFormatException ex) {
            showError("Ошибка ввода");
            return;
        }

        Double result = compute(firstOperand, secondOperand, pendingOperator);
        if (result == null) {
            return;
        }

        display.setText(formatNumber(result));
        firstOperand = null;
        pendingOperator = null;
        startNewNumber = true;
    }

    private Double compute(double a, double b, String op) {
        double result = switch (op) {
            case "+" -> a + b;
            case "-" -> a - b;
            case "*" -> a * b;
            case "/" -> {
                if (b == 0.0) {
                    showError("Ошибка: деление на 0");
                    yield Double.NaN;
                }
                yield a / b;
            }
            default -> Double.NaN;
        };

        if (Double.isNaN(result) || Double.isInfinite(result)) {
            if (!hasError) {
                showError("Ошибка: деление на 0");
            }
            return null;
        }
        return result;
    }

    private String formatNumber(double value) {
        if (value == 0.0) {
            return "0";
        }
        if (value == (long) value && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        String formatted = Double.toString(value);
        if (formatted.length() > MAX_DISPLAY_SIZE) {
            return formatted.substring(0, MAX_DISPLAY_SIZE);
        }
        return formatted;
    }

    private GridPane createKeyboard() {
        String[][] layout = {
                {"C", "AC"},
                {"7", "8", "9", "/"},
                {"4", "5", "6", "*"},
                {"1", "2", "3", "-"},
                {"0", ".", "=", "+"},
        };
        GridPane pane = new GridPane();
        pane.setHgap(8);
        pane.setVgap(8);

        for (int row = 0; row < layout.length; row++) {
            for (int col = 0; col < layout[row].length; col++) {
                String label = layout[row][col];
                Button btn = new Button(label);
                btn.setPrefSize(55, 45);

                bindAction(btn, label);
                pane.add(btn, col, row);
            }
        }

        return pane;
    }

    private void bindAction(Button btn, String label) {
        switch (label) {
            case "0", "1", "2", "3", "4", "5", "6", "7", "8", "9" -> btn.setOnAction(event -> appendDigit(label));
            case "." -> btn.setOnAction(event -> appendDot());
            case "+", "-", "*", "/" -> btn.setOnAction(event -> handleOperator(label));
            case "=" -> btn.setOnAction(e -> calculate());
            case "AC" -> btn.setOnAction(e -> deleteAllChars());
            case "C" -> btn.setOnAction(e -> deleteLastChar());
            default -> {
            }
        }
    }

    private void handleKeyPressed(KeyEvent event) {
        switch (event.getCode()) {
            case BACK_SPACE -> deleteLastChar();
            case DELETE -> deleteAllChars();
            case ENTER -> calculate();

            case PERIOD, DECIMAL -> appendDot();

            case PLUS, ADD -> handleOperator("+");
            case MINUS, SUBTRACT -> handleOperator("-");
            case MULTIPLY -> handleOperator("*");
            case DIVIDE, SLASH -> handleOperator("/");

            case DIGIT0, NUMPAD0 -> appendDigit("0");
            case DIGIT1, NUMPAD1 -> appendDigit("1");
            case DIGIT2, NUMPAD2 -> appendDigit("2");
            case DIGIT3, NUMPAD3 -> appendDigit("3");
            case DIGIT4, NUMPAD4 -> appendDigit("4");
            case DIGIT5, NUMPAD5 -> appendDigit("5");
            case DIGIT6, NUMPAD6 -> appendDigit("6");
            case DIGIT7, NUMPAD7 -> appendDigit("7");
            case DIGIT8, NUMPAD8 -> appendDigit("8");
            case DIGIT9, NUMPAD9 -> appendDigit("9");

            default -> {
            }
        }
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        display.setEditable(false);

        GridPane keyboard = createKeyboard();

        VBox root = new VBox(10, display, keyboard);
        root.setPadding(new Insets(12));

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);

        primaryStage.setScene(scene);
        primaryStage.setTitle("Калькулятор");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}