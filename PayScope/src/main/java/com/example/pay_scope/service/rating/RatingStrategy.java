package com.example.pay_scope.service.rating;

import java.util.List;

public interface RatingStrategy {

    /** Имя методики сохраняется вместе со значением рейтинга. */
    String name();

    /** @param delaysDays задержки по всем полностью оплаченным счетам клиента, не пустой список */
    RatingScore calculate(List<Integer> delaysDays);
}
