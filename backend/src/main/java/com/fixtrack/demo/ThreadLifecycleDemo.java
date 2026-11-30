package com.fixtrack.demo;

/**
 * Supporting viva demo showing Thread creation (Runnable & Thread subclass),
 * Thread.State lifecycle (NEW -> RUNNABLE -> TERMINATED), start() vs run(), and join().
 */
public class ThreadLifecycleDemo {

    private static class WarrantyCheckTask implements Runnable {
        private final String productName;

        WarrantyCheckTask(String productName) {
            this.productName = productName;
        }

        @Override
        public void run() {
            System.out.println("Checking warranty for " + productName
                    + " on thread: " + Thread.currentThread().getName());
        }
    }

    public static void main(String[] args) throws InterruptedException {
        // Calling run() directly executes on the main thread (no new OS thread)
        WarrantyCheckTask directTask = new WarrantyCheckTask("Direct-Call-Device");
        directTask.run();

        // Creating a Thread moves it to NEW state
        Thread worker = new Thread(new WarrantyCheckTask("Laptop-Pro"), "warranty-worker");
        System.out.println("Before start() state: " + worker.getState()); // NEW

        // Calling start() spawns a new thread and moves it to RUNNABLE
        worker.start();
        System.out.println("Just after start() state: " + worker.getState()); // RUNNABLE

        // join() waits for the worker thread to finish
        worker.join();
        System.out.println("After join() state: " + worker.getState()); // TERMINATED
    }
}
