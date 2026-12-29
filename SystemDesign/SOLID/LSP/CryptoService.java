package com.epam.SOLID.LSP;

public class CryptoService implements NonRefundPayment
{
    public void pay()
    {
        System.out.print("Processing Crypto Payment");
    }

    public void refund()
    {
        throw new RuntimeException("No refund supported");
    }
}
