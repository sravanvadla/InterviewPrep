package com.epam.ThreadConcepts;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class FutureSample
{
    public static void main(String[] args) throws InterruptedException
    {
        ExecutorService executorService = Executors.newFixedThreadPool(3);

        executorService.execute(() ->{
            try
            {
                Thread.sleep(2000);

                System.out.println(" Thread1 completed");
            }
            catch (InterruptedException e)
            {
              throw new RuntimeException(e);
            }
        });

        Future<?> future = executorService.submit(() ->{
            try
            {
                Thread.sleep(2000);

                System.out.println(" Thread2 completed");
            }
            catch (InterruptedException e)
            {
              throw new RuntimeException(e);
            }
        });

        Thread.sleep(5000);

        System.out.println(" Main thread completed");
    }
}
