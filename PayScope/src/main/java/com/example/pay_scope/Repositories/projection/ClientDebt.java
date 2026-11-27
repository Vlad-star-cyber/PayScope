package com.example.pay_scope.Repositories.projection;

import org.bson.types.ObjectId;

import java.math.BigDecimal;

public record ClientDebt(ObjectId clientId, BigDecimal totalDebt, long unpaidInvoices) {
}
