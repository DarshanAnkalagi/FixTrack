package com.fixtrack.demo;

import com.fixtrack.util.ReportCounter;
import java.util.ArrayList;
import java.util.List;

/**
 * Supporting viva demo comparing unsynchronized vs synchronized shared memory updates
 * on ReportCounter across multiple concurrent threads.
 */
public class SynchronizationDemo {

    public static void main(String[] args) throws InterruptedException {
        int threads = 10;
        int incrementsPerThread = 1000;
        int expected = threads * incrementsPerThread;

        ReportCounter unsafeCounter = new ReportCounter();
        runConcurrent(threads, incrementsPerThread, unsafeCounter::incrementUnsafe);
        System.out.println("Without synchronization -> expected=" + expected
                + ", actual=" + unsafeCounter.getCount() + " (lost updates possible)");

        ReportCounter safeCounter = new ReportCounter();
        runConcurrent(threads, incrementsPerThread, safeCounter::incrementAndGet);
        System.out.println("With synchronized     -> expected=" + expected
                + ", actual=" + safeCounter.getCount());
    }

    private static void runConcurrent(int threadCount, int loops, Runnable task) throws InterruptedException {
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            Thread t = new Thread(() -> {
                for (int j = 0; j < loops; j++) {
                    task.run();
                }
            });
            workers.add(t);
            t.start();
        }
        for (Thread t : workers) {
            t.join();
        }
    }
}
