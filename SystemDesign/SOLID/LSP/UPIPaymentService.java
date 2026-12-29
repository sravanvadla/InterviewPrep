package com.epam.SOLID.LSP;

public class UPIPaymentService implements RefundPayment
{
    public void pay()
    {
        System.out.print("Processing UPI payment");
    }

    public void refund()
    {
        System.out.print("Refund processing by UPI payment");
    }
}
