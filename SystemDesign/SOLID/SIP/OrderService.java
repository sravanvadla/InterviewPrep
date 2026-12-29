package com.epam.SOLID.SIP;
// Order Service has multiple reasons to change
// 1) Any order functionality changes
// 2) Any changes to payment related
// 3) Any changes to notifications related
public class OrderService
{
    void order()
    {
        System.out.print("Order the product");
    }

    void pay()
    {
        System.out.print("Processing the payment");
    }

    void sendNotification()
    {
        System.out.print("Sending the notification");
    }
}
