package com.example.multithreadinglab;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.util.ArrayList;
import java.util.List;

public class MainController {

    // Связываем элементы из FXML с полями в классе
    @FXML private TextField arraySizeField;
    @FXML private TextField maxThreadsField;
    @FXML private TextField complexityField;
    @FXML private TextField threadsStepField;
    @FXML private TextField complexityStepField;
    @FXML private Button startButton;
    @FXML private TextArea resultsArea;
    @FXML private LineChart<Number, Number> threadsChart;
    @FXML private LineChart<Number, Number> complexityChart;

    @FXML
    protected void handleStartButtonAction() {
        // Чтобы интерфейс не "зависал" во время долгих расчетов,
        // мы запускаем всю логику в отдельном фоновом потоке.
        Task<Void> calculationTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                // Блокируем кнопку, чтобы не запускать расчеты параллельно
                Platform.runLater(() -> {
                    startButton.setDisable(true);
                    resultsArea.clear();
                    threadsChart.getData().clear();
                    complexityChart.getData().clear();
                    resultsArea.appendText("Начинаем расчеты...\n");
                });

                // 1. Считываем входные данные
                int arraySize = Integer.parseInt(arraySizeField.getText());
                int maxThreads = Integer.parseInt(maxThreadsField.getText());
                int complexity = Integer.parseInt(complexityField.getText());
                int threadsStep = Integer.parseInt(threadsStepField.getText());
                int complexityStep = Integer.parseInt(complexityStepField.getText());

                // 2. Выводим информацию о системе
                OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
                int coreCount = osBean.getAvailableProcessors();
                Platform.runLater(() -> {
                    resultsArea.appendText("--- Параметры системы ---\n");
                    resultsArea.appendText("Количество логических ядер: " + coreCount + "\n\n");
                });

                CalculationService service = new CalculationService(arraySize);

                // 3. Расчет для Графика 1 (зависимость от числа потоков)
                runThreadsAnalysis(service, maxThreads, threadsStep, complexity, coreCount);

                // 4. Расчет для Графика 2 (зависимость от сложности)
                runComplexityAnalysis(service, complexity, complexityStep, coreCount);

                // Возвращаем кнопку в активное состояние
                Platform.runLater(() -> startButton.setDisable(false));
                return null;
            }
        };

        // Запускаем фоновую задачу
        new Thread(calculationTask).start();
    }

    private void runThreadsAnalysis(CalculationService service, int maxThreads, int threadsStep, int complexity, int coreCount) {
        Platform.runLater(() -> resultsArea.appendText("--- График 1: Время от числа потоков ---\n"));

        // Серии данных для графиков
        XYChart.Series<Number, Number> singleThreadSeries = new XYChart.Series<>();
        singleThreadSeries.setName("Без многопоточности (1 поток)");

        XYChart.Series<Number, Number> classicThreadsSeries = new XYChart.Series<>();
        classicThreadsSeries.setName("С многопоточностью (Thread)");

        XYChart.Series<Number, Number> executorSeries = new XYChart.Series<>();
        executorSeries.setName("С многопоточностью (ExecutorService)");

        // Этап 1.1: Однопоточный расчет (точка 1)
        long singleThreadTime = service.calculateSingleThread(complexity);
        Platform.runLater(() -> {
            resultsArea.appendText(String.format("Время без многопоточности (1 поток): %d мс\n", singleThreadTime));
            for (int i = 1; i <= maxThreads; i += threadsStep) {
                singleThreadSeries.getData().add(new XYChart.Data<>(i, singleThreadTime));
            }
        });

        // Переменные для поиска точек 2 и 3
        long minTimeThreads = Long.MAX_VALUE;
        int optimalThreads = 0;
        List<Point> threadPoints = new ArrayList<>();

        // Этап 1.2: Многопоточный расчет (класс Thread)
        for (int i = 1; i <= maxThreads; i += threadsStep) {
            long executionTime = service.calculateWithThreads(complexity, i);
            threadPoints.add(new Point(i, executionTime));

            if (executionTime < minTimeThreads) {
                minTimeThreads = executionTime;
                optimalThreads = i;
            }
            final int currentThreads = i;
            final long finalExecutionTime = executionTime; // Нужна final-копия
            Platform.runLater(() -> {
                classicThreadsSeries.getData().add(new XYChart.Data<>(currentThreads, finalExecutionTime));
                resultsArea.appendText(String.format("Thread | Потоков: %d, Время: %d мс\n", currentThreads, finalExecutionTime));
            });
        }

        // Этап 1.3: Многопоточный расчет (ExecutorService)
        for (int i = 1; i <= maxThreads; i += threadsStep) {
            long executionTime = service.calculateWithExecutorService(complexity, i);
            final int currentThreads = i;
            final long finalExecutionTime = executionTime; // Нужна final-копия
            Platform.runLater(() -> {
                executorSeries.getData().add(new XYChart.Data<>(currentThreads, finalExecutionTime));
                resultsArea.appendText(String.format("Executor | Потоков: %d, Время: %d мс\n", currentThreads, finalExecutionTime));
            });
        }

        // Создаем final-копии для использования в лямбде
        final int finalOptimalThreads = optimalThreads;
        final long finalMinTimeThreads = minTimeThreads;
        final Point point3 = threadPoints.isEmpty() ? null : threadPoints.get(threadPoints.size() - 1);

        // Обновляем UI с графиками и результатами
        Platform.runLater(() -> {
            threadsChart.getData().addAll(singleThreadSeries, classicThreadsSeries, executorSeries);
            resultsArea.appendText("\n--- Анализ точек для Thread ---\n");
            resultsArea.appendText(String.format("Точка 1 (1 поток): X=1, Y=%d\n", singleThreadTime));
            resultsArea.appendText(String.format("Точка 2 (min время): X=%d, Y=%d\n", finalOptimalThreads, finalMinTimeThreads));
            if (point3 != null) {
                resultsArea.appendText(String.format("Точка 3 (max потоков): X=%d, Y=%d\n", point3.x, point3.y));
            }
        });
    }

    private void runComplexityAnalysis(CalculationService service, int startComplexity, int step, int threads) {
        Platform.runLater(() -> resultsArea.appendText("\n--- График 2: Время от сложности (потоков: " + threads + ") ---\n"));

        XYChart.Series<Number, Number> singleThreadSeries = new XYChart.Series<>();
        singleThreadSeries.setName("Без многопоточности");

        XYChart.Series<Number, Number> multiThreadSeries = new XYChart.Series<>();
        multiThreadSeries.setName("С многопоточностью (" + threads + " потоков)");

        Point point4 = null;

        for (int k = 0; k <= startComplexity * 2; k += step) {
            if (k == 0) continue; // Сложность 0 не имеет смысла
            long timeSingle = service.calculateSingleThread(k);
            long timeMulti = service.calculateWithExecutorService(k, threads);

            if (k == startComplexity) { // Запоминаем точку 4
                point4 = new Point(k, timeMulti);
            }

            final int currentK = k;
            Platform.runLater(() -> {
                singleThreadSeries.getData().add(new XYChart.Data<>(currentK, timeSingle));
                multiThreadSeries.getData().add(new XYChart.Data<>(currentK, timeMulti));
                resultsArea.appendText(String.format("Сложность: %d, Время (1 поток): %d мс, Время (%d потоков): %d мс\n", currentK, timeSingle, threads, timeMulti));
            });
        }

        final Point finalPoint4 = point4;
        Platform.runLater(() -> {
            complexityChart.getData().addAll(singleThreadSeries, multiThreadSeries);
            if (finalPoint4 != null) {
                resultsArea.appendText("\n--- Анализ точек ---\n");
                resultsArea.appendText(String.format("Точка 4 (заданная сложность): X=%d, Y=%d\n", finalPoint4.x, finalPoint4.y));
            }
        });
    }

    // Вспомогательный класс для хранения координат точек (виден всем методам)
    private static class Point {
        final int x;
        final long y;
        Point(int x, long y) {
            this.x = x;
            this.y = y;
        }
    }
}