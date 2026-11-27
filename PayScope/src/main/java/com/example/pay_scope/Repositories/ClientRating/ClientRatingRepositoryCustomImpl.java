package com.example.pay_scope.Repositories.ClientRating;

import com.example.pay_scope.Repositories.projection.LatestClientRating;
import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.ClientRating;
import com.example.pay_scope.entities.enums.RatingCategory;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import com.example.pay_scope.Repositories.MongoValues;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClientRatingRepositoryCustomImpl implements ClientRatingRepositoryCustom{
    private final MongoTemplate template;

    public ClientRatingRepositoryCustomImpl(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public List<LatestClientRating> findLatestForAllClients(Integer minScore, Integer maxScore, boolean ascending) {
        List<AggregationOperation> ops = new ArrayList<>();
        // последнее значение по каждому клиенту: сортировка по дате расчёта и first() в группе
        ops.add(Aggregation.sort(Sort.Direction.DESC, "calculatedAt"));
        ops.add(Aggregation.group("clientId")
                .first("score").as("score")
                .first("category").as("category")
                .first("calculatedAt").as("calculatedAt")
                .first("delayedInvoicesCount").as("delayedInvoicesCount")
                .first("avgDelayDays").as("avgDelayDays"));

        if (minScore != null || maxScore != null) {
            Criteria c = Criteria.where("score");
            if (minScore != null) c = c.gte(minScore);
            if (maxScore != null) c = c.lte(maxScore);
            ops.add(Aggregation.match(c));
        }
        ops.add(Aggregation.sort(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, "score"));

        Aggregation agg = Aggregation.newAggregation(ClientRating.class, ops);
        List<Document> rows = template.aggregate(agg, ClientRating.class, Document.class).getMappedResults();
        if (rows.isEmpty()) return List.of();

        List<ObjectId> ids = rows.stream().map(d -> d.getObjectId("_id")).toList();
        Map<ObjectId, String> names = new HashMap<>();
        template.find(Query.query(Criteria.where("_id").in(ids)), Client.class)
                .forEach(c -> names.put(c.getId(), c.getName()));

        List<LatestClientRating> result = new ArrayList<>(rows.size());
        for (Document d : rows) {
            ObjectId id = d.getObjectId("_id");
            Number delayed = (Number) d.get("delayedInvoicesCount");
            Number avg = (Number) d.get("avgDelayDays");
            result.add(new LatestClientRating(
                    id,
                    names.getOrDefault(id, ""),
                    ((Number) d.get("score")).intValue(),
                    RatingCategory.valueOf(d.getString("category")),
                    MongoValues.instant(d.get("calculatedAt")),
                    delayed == null ? null : delayed.intValue(),
                    avg == null ? null : avg.doubleValue()));
        }
        return result;
    }
}
