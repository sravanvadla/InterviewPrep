package com.epam.SOLID.LSP;

public class NetBankingService implements RefundPayment
{
    public void pay()
    {
        System.out.print("Processing NetBanking");
    }

    public void refund()
    {
        System.out.print("Refund processing by Netbanking");
    }
}
