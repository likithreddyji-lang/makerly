package com.makerly.service;

public interface RazorpayGateway {
    String createOrder(long amountPaise, String receipt, String currency);
}
