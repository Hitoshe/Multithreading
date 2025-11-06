package com.example.multithreadinglab;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;

// Тут вычисления

public class CalculationService {

    // Приватное финальное поле для хранения исходного массива данных
    private final double[] sourceArray;

    /**
     * Конструктор класса. Вызывается при создании объекта CalculationService.
     * @param arraySize Размер массива, который будет создан и обработан.
     */
    public CalculationService(int arraySize) {
        // Инициализируем массив заданным размером.
        this.sourceArray = new double[arraySize];
        // Создаем объект для генерации случайных чисел.
        Random random = new Random();
        // В цикле заполняем каждую ячейку массива случайным числом от 0 до 100.
        for (int i = 0; i < arraySize; i++) {
            sourceArray[i] = random.nextDouble() * 100; // Заполняем случайными числами
        }
    }

    /**
     * Основной алгоритм из лабораторной работы, имитирующий тяжелую вычислительную нагрузку.
     * @param complexity K - параметр сложности. Чем он выше, тем дольше работает метод.
     * @param fromIndex  Начальный индекс в массиве, с которого начинается обработка.
     * @param toIndex    Конечный индекс в массиве, до которого идет обработка (не включая сам toIndex).
     */
    private void processPart(int complexity, int fromIndex, int toIndex) {
        // Тут работаем

        // Внешний цикл: проходим по указанной части исходного массива.
        for (int i = fromIndex; i < toIndex; i++) {
            // Временная переменная для накопления результата, имитирует элемент b[i] из задания
            double temp = 0;
            // Внутренний цикл: выполняется 'complexity' раз для КАЖДОГО элемента массива
            for (int j = 0; j < complexity; j++) {
                // Выполняем математику чтобы загрузить проц
                temp += Math.pow(sourceArray[i], 1.789);
            }
        }
    }

    // --- Вариант 1: Однопоточный расчет ---

    /**
     * Выполняет вычисления в одном потоке. Служит эталоном для сравнения.
     * @param complexity Параметр сложности вычислений.
     * @return Время выполнения в миллисекундах.
     */
    public long calculateSingleThread(int complexity) {
        // Запоминаем время начала вычислений включая таймер
        long startTime = System.currentTimeMillis();
        // Вызываем метод обработки для ВСЕГО массива, от индекса 0 до самого конца
        processPart(complexity, 0, sourceArray.length);
        // Запоминаем время окончания вычислений
        long endTime = System.currentTimeMillis();
        // Возвращаем разницу между временем окончания и начала
        return endTime - startTime;
    }

    // --- Вариант 2: Использование класса Thread ---

    /**
     * Выполняет вычисления, разделяя работу между несколькими потоками, созданными вручную.
     * @param complexity Параметр сложности вычислений.
     * @param numThreads Количество потоков, которые нужно создать.
     * @return Общее время выполнения в миллисекундах.
     */
    public long calculateWithThreads(int complexity, int numThreads) {
        // Запускаем общий таймер для всей операции
        long startTime = System.currentTimeMillis();
        // Создаем список для хранения ссылок на все созданные потоки, чтобы в конце их дождаться и не скипнуть
        List<Thread> threads = new ArrayList<>();
        // Вычисляем, какой "кусок" массива достанется каждому потоку
        int chunkSize = sourceArray.length / numThreads;

        // Цикл для создания и запуска каждого потока
        for (int i = 0; i < numThreads; i++) {
            // Вычисляем начальный индекс для i-го потока
            final int fromIndex = i * chunkSize;
            // Вычисляем конечный индекс. Для последнего потока берем весь остаток массива чтобы он все ДОвыполнял
            final int toIndex = (i == numThreads - 1) ? sourceArray.length : fromIndex + chunkSize;

            // Создаем новый объект потока
            // Внутрь передаем лямбда-выражение - это задачи для потока
            Thread thread = new Thread(() -> processPart(complexity, fromIndex, toIndex));
            // Добавляем созданный поток в список
            threads.add(thread);
            // Запускаем поток. Он начинает выполняться параллельно с основным
            thread.start();
        }

        // Цикл для ожидания завершения ВСЕХ запущенных потоков
        for (Thread thread : threads) {
            try {
                // Метод join() блокирует текущий (основной) поток до тех пор,
                // пока поток 'thread', у которого вызван join(), не завершит свою работу.
                thread.join();
            } catch (InterruptedException e) {
                // Если ожидание было прервано, восстанавливаем флаг прерывания
                Thread.currentThread().interrupt();
                e.printStackTrace();
            }
        }

        // Останавливаем таймер только после того, как все потоки завершились
        long endTime = System.currentTimeMillis();
        // Возвращаем общее время выполнения
        return endTime - startTime;
    }

    // --- Вариант 3: Использование ExecutorService (аналог Task в C#) ---

    /**
     * Выполняет вычисления с помощью пула потоков (ExecutorService). Это более современный подход.
     * @param complexity Параметр сложности вычислений.
     * @param numThreads Размер пула потоков (сколько потоков будет работать одновременно).
     * @return Общее время выполнения в миллисекундах.
     */
    public long calculateWithExecutorService(int complexity, int numThreads) {
        // Запускаем таймер
        long startTime = System.currentTimeMillis();
        // Создаем пул потоков фиксированного размера. Потоки в этом пуле будут переиспользоваться
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        // Вычисляем размер "куска" массива для каждой задачи
        int chunkSize = sourceArray.length / numThreads;

        // Цикл для создания и отправки задач в пул
        for (int i = 0; i < numThreads; i++) {
            // Вычисляем границы для каждой задачи так же, как и в предыдущем методе
            final int fromIndex = i * chunkSize;
            final int toIndex = (i == numThreads - 1) ? sourceArray.length : fromIndex + chunkSize;

            // Отправляем задачу в пул на выполнение. Пул сам выберет свободный поток для ее выполнения
            executor.submit(() -> processPart(complexity, fromIndex, toIndex));
        }

        // Говорим пулу, что новых задач больше не будет. Он должен доделать уже принятые
        executor.shutdown();
        try {
            // Ожидаем завершения всех задач в пуле
            // Устанавливаем большой таймаут (1 час), чтобы точно дождаться (Хотя это уже жирно слишком)
            if (!executor.awaitTermination(1, TimeUnit.HOURS)) {
                // Если за час задачи не выполнились, пытаемся принудительно их остановить
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            // Если ожидание было прервано, также принудительно останавливаем все
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            e.printStackTrace();
        }

        // Останавливаем таймер после завершения всех задач в пуле
        long endTime = System.currentTimeMillis();
        // Возвращаем общее время
        return endTime - startTime;
    }
}