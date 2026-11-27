package com.example.pay_scope.service.rating;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Методика по задержкам оплаты: чем меньше доля просроченных счетов и чем короче просрочки, тем выше оценка.
 * <pre>
 * score = 100 − countWeight × (просроченные / оплаченные)
 *             − durationWeight × min(1, средняя просрочка по просроченным / maxDelayDays)
 * </pre>
 * Веса и предельная просрочка вынесены в конфигурацию (NFR-24). Значения по умолчанию – предположение,
 * их нужно согласовать с руководителем.
 */
@Component
public class DelayBasedRatingStrategy implements RatingStrategy {

    @Value("${app.rating.count-weight:50}")
    private double countWeight;
    @Value("${app.rating.duration-weight:50}")
    private double durationWeight;
    @Value("${app.rating.max-delay-days:30}")
    private double maxDelayDays;

    @Override
    public String name() { return "DELAY_BASED_V1"; }

    @Override
    public RatingScore calculate(List<Integer> delaysDays) {
        if (delaysDays.isEmpty()) throw new IllegalArgumentException("Нет оплаченных счетов для расчёта рейтинга");

        int paid = delaysDays.size();
        List<Integer> delayed = delaysDays.stream().filter(d -> d > 0).toList();
        double delayedShare = (double) delayed.size() / paid;
        double avgOfDelayed = delayed.stream().mapToInt(Integer::intValue).average().orElse(0);

        double penalty = countWeight * delayedShare
                + durationWeight * Math.min(1.0, avgOfDelayed / maxDelayDays);
        int score = (int) Math.max(0, Math.min(100, Math.round(100 - penalty)));

        double avgAll = delaysDays.stream().mapToInt(Integer::intValue).average().orElse(0);
        return new RatingScore(score, paid, delayed.size(), avgAll);
    }
}
