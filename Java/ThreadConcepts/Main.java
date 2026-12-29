package com.epam.ThreadConcepts;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main
{
    public static void main(String[] args) throws ExecutionException, InterruptedException
    {
        ExecutorService executorService = Executors.newFixedThreadPool(3);

        executorService.execute(() -> System.out.println(" Task 1 is executing " +
                Thread.currentThread().getName()));

        executorService.execute(() -> System.out.println(" Task 2 is executing " +
                Thread.currentThread().getName()));

        executorService.execute(() -> System.out.println(" Task 3 is executing " +
                Thread.currentThread().getName()));

        executorService.execute(() -> System.out.println(" Task 4 is executing " +
                Thread.currentThread().getName()));

        for (int i=0; i < 100; i++)
        {
            executorService.execute(() -> System.out.println(" Thread is executing " + Thread.currentThread().getName()));
        }


        System.out.println(" Main is executing " + Thread.currentThread().getName());

        Future<Integer> result = executorService.submit(() -> 5*5);

        System.out.println(" Main is executing " + result.get());
    }
}