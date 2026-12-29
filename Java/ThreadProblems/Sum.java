package com.epam.ThreadProblems;

import java.util.concurrent.Callable;

public class Sum implements Callable<Integer>
{
    private final Integer start;
    private final Integer end;

    Sum(int start, int end)
    {
        this.start = start;
        this.end = end;
    }

//    public boolean hasSum()
//    {
//        return true;
//    }

    @Override
    public Integer call()
    {
        int sum = 0;

        for (int i=start; i <= end; i++)
        {
            sum = sum + i;
        }

        System.out.println(" Sum from " + start + " to " + end + " is " + sum);

        return sum;
    }
}
