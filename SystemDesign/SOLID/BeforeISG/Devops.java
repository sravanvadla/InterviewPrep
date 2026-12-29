package com.epam.SOLID.BeforeISG;

public class Devops implements Employee
{
    @Override
    public void writeCode() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void testCode() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void deployApplication() {
        System.out.println("Deploy the application");
    }
}
