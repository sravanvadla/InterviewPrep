package com.epam.SOLID.LSP;

public class CreditCardService implements RefundPayment
{
    public void pay()
    {
        System.out.print("Processing UPI Payment");
    }

    public void refund()
    {
        System.out.print("Refund processing by credit card");
    }
}