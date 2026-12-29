package com.epam.SOLID.BeforeISG;

public class Developer implements Employee
{
    @Override
    public void writeCode()
    {
        System.out.println("Write the code");
    }

    @Override
    public void testCode()
    {
        System.out.println("Tets the code");
    }

    @Override
    public void deployApplication()
    {
        throw new UnsupportedOperationException();
    }
}
