package com.epam.SOLID.LSP;

import java.util.List;

public class PaymentServiceInvocation
{
    public static void main(String[] args) {

        CreditCardService creditCardService = new CreditCardService();
        NetBankingService netBankingService = new NetBankingService();
        CryptoService cryptoService = new CryptoService();

        List<NonRefundPayment> nonRefundPayments = List.of(cryptoService);

        List<RefundPayment> paymentServices = List.of(creditCardService, netBankingService);

        for (RefundPayment paymentService : paymentServices)
        {
            paymentService.pay();
            paymentService.refund();
        }

        for (NonRefundPayment paymentService : nonRefundPayments)
        {
            paymentService.pay();
        }
    }
}