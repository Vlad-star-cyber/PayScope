package com.example.pay_scope.Repositories.projection;

import org.bson.types.ObjectId;

public record ClientDelayStat(ObjectId clientId, String clientName, double avgDelayDays, long paidInvoices) {
}
