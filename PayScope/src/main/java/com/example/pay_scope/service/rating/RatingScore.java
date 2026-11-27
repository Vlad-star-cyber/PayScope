package com.example.pay_scope.service.rating;

public record RatingScore(int score, int paidInvoices, int delayedInvoices, double avgDelayDays) {}
