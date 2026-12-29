package com.epam.ThreadConcepts;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class FutureVsCompletableFuture
{
    public static void main(String[] args) throws ExecutionException, InterruptedException {
        ExecutorService executorService = Executors.newFixedThreadPool(3);

        Future<String> future = executorService.submit(() -> {
            System.out.println("Fetching the name ");
            return "Shivam";
        });

        String name = future.get();

        System.out.println(" Sending email to " + name);

        executorService.shutdown();;
    }
}
