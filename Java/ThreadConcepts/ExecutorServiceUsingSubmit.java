package com.epam.ThreadConcepts;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ExecutorServiceUsingSubmit
{
    public static void main(String[] args) throws ExecutionException, InterruptedException
    {
        ExecutorService executorService = Executors.newFixedThreadPool(3);

        Future<?> future1 = executorService.submit(() -> {
            try
            {
                Thread.sleep(2000);
                System.out.println("SMS Sent");
            }
            catch (InterruptedException e)
            {
                throw new RuntimeException(e);
            }
        });

        Future<?> future2 = executorService.submit(() -> {
            try
            {
                Thread.sleep(2000);
                System.out.println("Email Sent");
            }
            catch (InterruptedException e)
            {
                throw new RuntimeException(e);
            }
        });

        Future<?> future3 = executorService.submit(() -> {
            try
            {
                Thread.sleep(2000);
                System.out.println("Notification Sent");
            }
            catch (InterruptedException e)
            {
                throw new RuntimeException(e);
            }
        });

        future3.cancel(false);
        System.out.println(future1.isDone());
        future2.get();
        future3.get();

        System.out.println(" All communications sent");
        System.out.println(future1.isDone());


    }
}
