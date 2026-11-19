package com.example.pay_scope.Repositories.filter;

import org.bson.types.ObjectId;

import java.time.LocalDate;

public record PaymentFilter(ObjectId clientId, ObjectId invoiceId, LocalDate from, LocalDate to) {

    public static PaymentFilter ofClient(ObjectId clientId) {
        return new PaymentFilter(clientId, null, null, null);
    }
}
