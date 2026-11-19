package com.example.pay_scope.Repositories.filter;

import com.example.pay_scope.entities.enums.InvoiceStatus;
import org.bson.types.ObjectId;

import java.time.LocalDate;

public record InvoiceFilter(ObjectId clientId, InvoiceStatus status, LocalDate dueFrom, LocalDate dueTo) {

    public static InvoiceFilter none() {
        return new InvoiceFilter(null, null, null, null);
    }

    public static InvoiceFilter ofClient(ObjectId clientId) {
        return new InvoiceFilter(clientId, null, null, null);
    }
}
