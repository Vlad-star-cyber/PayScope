package com.example.pay_scope.controllers;

import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.RatingService;
import com.example.pay_scope.service.dto.Views.RatingDetails;
import com.example.pay_scope.service.dto.Views.RatingView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-13 «Просматривать рейтинг клиентов», UC-17 (FR-31, FR-32, FR-36). */
@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;

    /** Текущие рейтинги всех клиентов: фильтр по значению и сортировка. */
    @GetMapping
    public List<RatingView> listLatest(@AuthenticationPrincipal AuthUser actor,
                                       @RequestParam(required = false) Integer minScore,
                                       @RequestParam(required = false) Integer maxScore,
                                       @RequestParam(defaultValue = "false") boolean ascending) {
        return ratingService.listLatest(actor, minScore, maxScore, ascending);
    }

    /** Динамика рейтинга и история задержек клиента (для администратора). */
    @GetMapping("/clients/{clientId}")
    public RatingDetails details(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId clientId) {
        return ratingService.details(actor, clientId);
    }

    /** Собственный рейтинг клиента и его динамика, без истории задержек. */
    @GetMapping("/my")
    public RatingDetails myRating(@AuthenticationPrincipal AuthUser actor) {
        return ratingService.myRating(actor);
    }
}