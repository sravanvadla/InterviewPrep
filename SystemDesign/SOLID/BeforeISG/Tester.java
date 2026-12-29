package com.epam.SOLID.BeforeISG;

public class Tester implements  Employee
{

    @Override
    public void writeCode() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void testCode() {
        System.out.println("Test the application");
    }

    @Override
    public void deployApplication() {
        throw new UnsupportedOperationException();
    }
}
