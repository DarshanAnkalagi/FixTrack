package com.fixtrack.util;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ReportCounterTest {

    @Test
    void synchronizedCounterPreventsLostUpdates() throws InterruptedException {
        int threads = 8;
        int loops = 500;
        int expected = threads * loops;

        ReportCounter safe = new ReportCounter();
        runConcurrent(threads, loops, safe::incrementAndGet);
        assertEquals(expected, safe.getCount());

        ReportCounter unsafe = new ReportCounter();
        runConcurrent(threads, loops, unsafe::incrementUnsafe);
        assertTrue(unsafe.getCount() <= expected);
    }

    private void runConcurrent(int threadCount, int loops, Runnable task) throws InterruptedException {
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
