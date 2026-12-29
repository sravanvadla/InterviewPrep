package com.epam.ThreadProblems;

public class PrintPingPong
{
    static final Object lock =  new Object();
    static String print = "Ping";

    public static void main(String[] args) throws InterruptedException {
        Runnable printPing = new Runnable() {
            @Override
            public void run() {
                synchronized (lock) {
                    for (int i = 0; i < 10; i++) {
                        if (!print.equals("Ping")) {
                            try {
                                lock.wait();
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        System.out.print(" Ping");
                        print = "Pong";
                        lock.notify();
                    }
                }
            }
        };

        Runnable printPong = new Runnable() {
            @Override
            public void run() {
                synchronized (lock) {
                    for (int i = 0; i < 10; i++) {
                        if (!print.equals("Pong")) {
                            try {
                                lock.wait();
                            } catch (InterruptedException e) {

                            }
                        }

                        System.out.print("Pong");
                        print = "Ping";
                        lock.notify();
                    }
                }
            }
        };

        Thread ping = new Thread(printPing);
        Thread pong = new Thread(printPong);

        ping.start();
        pong.start();
        }

}