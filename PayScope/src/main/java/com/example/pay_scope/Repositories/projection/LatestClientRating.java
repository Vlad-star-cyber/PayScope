package com.example.pay_scope.Repositories.projection;

import com.example.pay_scope.entities.enums.RatingCategory;
import org.bson.types.ObjectId;

import java.time.Instant;

public record LatestClientRating(
        ObjectId clientId,
        String clientName,
        int score,
        RatingCategory category,
        Instant calculatedAt,
        Integer delayedInvoicesCount,
        Double avgDelayDays) {
}
