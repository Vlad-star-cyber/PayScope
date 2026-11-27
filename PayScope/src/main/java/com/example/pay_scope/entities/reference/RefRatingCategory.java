package com.example.pay_scope.entities.reference;

import org.springframework.data.mongodb.core.mapping.Document;

@Document("ref_rating_categories")
public class RefRatingCategory extends ReferenceItem {

    private Integer minScore;
    private Integer maxScore;

    public Integer getMinScore() { return minScore; }
    public void setMinScore(Integer minScore) { this.minScore = minScore; }
    public Integer getMaxScore() { return maxScore; }
    public void setMaxScore(Integer maxScore) { this.maxScore = maxScore; }
}
