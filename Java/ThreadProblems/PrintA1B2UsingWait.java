package com.epam.ThreadProblems;

public class PrintA1B2UsingWait
{
    final static Object lock = new Object();
    static boolean isLetter = true;

    public static void main(String[] args) throws InterruptedException {
        Runnable printLetters = new Runnable() {
            @Override
            public void run() {
                for (char ch = 'A'; ch <= 'Z'; ++ch) {
                    synchronized (lock) {
                        if (!isLetter) {
                            try {
                                lock.wait();
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        System.out.print(" " + ch);
                        isLetter = false;
                        lock.notify();
                    }
                }
            }
        };


        Runnable printNumbers = new Runnable()
        {
            @Override
            public void run()
            {
                for (int i = 1; i <= 26; i++)
                {
                    synchronized (lock)
                    {
                        if (isLetter)
                        {
                            try {
                                lock.wait();
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        System.out.print(" " + i);
                        isLetter = true;
                        lock.notify();
                    }
                }
            }
        };

        Thread letterThread = new Thread(printLetters);
        Thread numberThread = new Thread(printNumbers);

        letterThread.start();
        numberThread.start();

        letterThread.join();
        numberThread.join();
    }
}
