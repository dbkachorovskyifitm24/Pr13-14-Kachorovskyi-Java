import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class Main {

    private static final int ARRAY_SIZE = 10_000_000;
    private static final int NUM_THREADS = 4;

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        System.out.println("=== ЗАВДАННЯ 1: Паралельна обробка масиву ===");
        runParallelTask();
        System.out.println("\n---------------------------------------------\n");

        System.out.println("=== ЗАВДАННЯ 2: Race Condition та Synchronized ===");
        runRaceConditionDemo();
        System.out.println("\n---------------------------------------------\n");

        System.out.println("=== ЗАВДАННЯ 3: Atomic Integer ===");
        runAtomicDemo();
        System.out.println("\n---------------------------------------------\n");

        System.out.println("=== ЗАВДАННЯ 4: Deadlock та його усунення ===");
        runDeadlockDemo();
    }

    // ---------------------------------------------------------
    // 1. Паралельна задача (сума елементів масиву)
    // ---------------------------------------------------------
    private static void runParallelTask() throws ExecutionException, InterruptedException {
        int[] data = new int[ARRAY_SIZE];
        Random random = new Random();
        for (int i = 0; i < ARRAY_SIZE; i++) data[i] = random.nextInt(10);

        long start = System.currentTimeMillis();

        // Використовуємо ExecutorService для керування потоками
        ExecutorService executor = Executors.newFixedThreadPool(NUM_THREADS);
        List<Future<Long>> futures = new ArrayList<>();

        int chunkSize = ARRAY_SIZE / NUM_THREADS;

        for (int i = 0; i < NUM_THREADS; i++) {
            final int startIdx = i * chunkSize;
            final int endIdx = (i == NUM_THREADS - 1) ? ARRAY_SIZE : (i + 1) * chunkSize;

            futures.add(executor.submit(() -> {
                long sum = 0;
                for (int j = startIdx; j < endIdx; j++) {
                    sum += data[j];
                }
                return sum;
            }));
        }

        long totalSum = 0;
        for (Future<Long> future : futures) {
            totalSum += future.get();
        }
        executor.shutdown();

        long end = System.currentTimeMillis();
        System.out.println("Сума елементів: " + totalSum);
        System.out.println("Час виконання (Parallel): " + (end - start) + " ms");
    }

    // ---------------------------------------------------------
    // 2. Race Condition (Counter)
    // ---------------------------------------------------------
    static class Counter {
        int value = 0;
        // synchronized метод виправляє Race Condition
        public synchronized void increment() {
            value++;
        }
        // Метод без синхронізації (для демонстрації помилки)
        public void incrementUnsafe() {
            value++;
        }
    }

    private static void runRaceConditionDemo() throws InterruptedException {
        Counter unsafeCounter = new Counter();
        Counter safeCounter = new Counter();
        int iterations = 100_000;

        Thread t1 = new Thread(() -> { for(int i=0; i<iterations; i++) unsafeCounter.incrementUnsafe(); });
        Thread t2 = new Thread(() -> { for(int i=0; i<iterations; i++) unsafeCounter.incrementUnsafe(); });

        t1.start(); t2.start();
        t1.join(); t2.join();

        System.out.println("Unsafe Counter (Очікуємо 200000): " + unsafeCounter.value + " (RACE CONDITION!)");

        // Тепер безпечний варіант
        long start = System.nanoTime();
        Thread t3 = new Thread(() -> { for(int i=0; i<iterations; i++) safeCounter.increment(); });
        Thread t4 = new Thread(() -> { for(int i=0; i<iterations; i++) safeCounter.increment(); });

        t3.start(); t4.start();
        t3.join(); t4.join();
        long end = System.nanoTime();

        System.out.println("Synchronized Counter (Очікуємо 200000): " + safeCounter.value + " (CORRECT)");
        System.out.println("Час виконання synchronized: " + (end - start) / 1000 + " us");
    }

    // ---------------------------------------------------------
    // 3. Atomic Types
    // ---------------------------------------------------------
    private static void runAtomicDemo() throws InterruptedException {
        AtomicInteger atomicCounter = new AtomicInteger(0);
        int iterations = 100_000;

        long start = System.nanoTime();
        Thread t1 = new Thread(() -> { for(int i=0; i<iterations; i++) atomicCounter.incrementAndGet(); });
        Thread t2 = new Thread(() -> { for(int i=0; i<iterations; i++) atomicCounter.incrementAndGet(); });

        t1.start(); t2.start();
        t1.join(); t2.join();
        long end = System.nanoTime();

        System.out.println("Atomic Counter: " + atomicCounter.get());
        System.out.println("Час виконання Atomic: " + (end - start) / 1000 + " us (Швидше за synchronized)");
    }

    // ---------------------------------------------------------
    // 4. Deadlock Simulation & Fix
    // ---------------------------------------------------------
    private static final Object lock1 = new Object();
    private static final Object lock2 = new Object();

    private static void runDeadlockDemo() throws InterruptedException {
        System.out.println("Демонстрація виправленого Deadlock (правильний порядок блокувань)...");

        // Щоб уникнути Deadlock, всі потоки повинні брати ресурси в ОДНАКОВОМУ порядку.
        // Lock1 -> Lock2

        Thread t1 = new Thread(() -> {
            synchronized (lock1) {
                System.out.println("Thread 1: Holding lock 1...");
                try { Thread.sleep(10); } catch (InterruptedException e) {}
                synchronized (lock2) {
                    System.out.println("Thread 1: Holding lock 1 & 2");
                }
            }
        });

        Thread t2 = new Thread(() -> {
            // FIX: Тут ми також беремо спочатку lock1, потім lock2. 
            // Якби ми взяли спочатку lock2, програма б зависла назавжди.
            synchronized (lock1) {
                System.out.println("Thread 2: Holding lock 1...");
                try { Thread.sleep(10); } catch (InterruptedException e) {}
                synchronized (lock2) {
                    System.out.println("Thread 2: Holding lock 1 & 2");
                }
            }
        });

        t1.start(); t2.start();
        t1.join(); t2.join();
        System.out.println("Deadlock успішно уникнуто!");
    }
}