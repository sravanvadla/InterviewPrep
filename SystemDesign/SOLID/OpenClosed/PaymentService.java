package com.epam.SOLID.OpenClosed;

public class PaymentService
{
    void pay(String paymentType)
    {
        if (paymentType.equals("UPI"))
        {
            System.out.print("Processing UPI Payment");
        }
        else if (paymentType.equals("Credit card"))
        {
            System.out.print("Processing credit card payment");
        }
        else if (paymentType.equals("NetBanking"))
        {
            System.out.print("Processing NetBanking");
        }
    }
}
