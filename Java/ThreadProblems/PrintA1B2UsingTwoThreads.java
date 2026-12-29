package com.epam.ThreadProblems;

public class PrintA1B2UsingTwoThreads
{
    public static void main(String[] args) throws InterruptedException {
        Runnable printLetters = (() -> {
            for (char ch = 'A'; ch <= 'Z' ; ch++)
            {
                System.out.print(" " + ch);
            }
        });

        Runnable printNumbers = ( () -> {
            for (int i=1; i <= 26; i++)
            {
                System.out.print(i + " ");
            }
        });

        Thread t1 = new Thread(printLetters);
        Thread t2 = new Thread(printNumbers);

        t1.start();
        t2.start();

        t1.join();
        t2.join();




    }
}
