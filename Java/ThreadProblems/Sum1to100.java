package com.epam.ThreadProblems;

import java.util.concurrent.*;

public class Sum1to100
{
    public static void main(String[] args) throws ExecutionException, InterruptedException {
        ExecutorService executorService = Executors.newFixedThreadPool(2);

        Future<Integer> future1 = executorService.submit(new Sum(1, 50));
        Future<Integer> future2 = executorService.submit(new Sum(51, 100));

        System.out.println(future1.get());
        System.out.println(future2.get());

        System.out.println( future1.get() + future2.get());
    }
}