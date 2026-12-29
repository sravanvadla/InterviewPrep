package com.epam.StreamOperations;

public class InterviewStreamQuestions
{
    public static void main(String[] args)
    {
        int i = 236839;

        int result = String.valueOf(i)
                        .chars()
                                .map(Character::getNumericValue)
                                        .sum();



        System.out.print(result);

    }
}
