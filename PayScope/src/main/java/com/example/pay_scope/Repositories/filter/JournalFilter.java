package com.example.pay_scope.Repositories.filter;

import com.example.pay_scope.entities.enums.BankResult;
import com.example.pay_scope.entities.enums.JournalReason;
import org.bson.types.ObjectId;

import java.time.Instant;

public record JournalFilter(Instant from, Instant to, ObjectId clientId, JournalReason reason, BankResult bankResult) {

    public static JournalFilter none() {
        return new JournalFilter(null, null, null, null, null);
    }
}
