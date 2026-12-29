package com.epam.ThreadConcepts;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ExecutorServiceSamples {
    public static void main(String[] args) throws ExecutionException, InterruptedException
    {
        ExecutorService executorService = Executors.newFixedThreadPool(3);

        executorService.execute(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" Email Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        executorService.execute(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" SMS Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        executorService.execute(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" Message Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        System.out.println("All notifications are sent");

        // All notifications are printed first. Which is wrong.
        // Execute() does not return anything, so we cannot track whether the task has completed or wait for execution.
        // So we use submit, it returns the future

        Future<?> future1 = executorService.submit(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" Email Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        Future<?> future2 = executorService.submit(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" SMS Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        Future<?> future3 = executorService.submit(() -> {
            try {
                Thread.sleep(2000);
                System.out.println(" Message Notification Sent");
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        future1.get();
        future2.get();
        future3.get();

        System.out.println("All notifications are sent");


    }
}
