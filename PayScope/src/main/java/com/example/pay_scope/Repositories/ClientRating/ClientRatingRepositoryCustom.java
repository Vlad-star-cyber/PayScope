package com.example.pay_scope.Repositories.ClientRating;

import com.example.pay_scope.Repositories.projection.LatestClientRating;

import java.util.List;

public interface ClientRatingRepositoryCustom {
    List<LatestClientRating> findLatestForAllClients(Integer minScore, Integer maxScore, boolean ascending);
}
