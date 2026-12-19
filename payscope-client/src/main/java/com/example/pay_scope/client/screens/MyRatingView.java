package com.example.pay_scope.client.screens;

import com.example.pay_scope.client.api.Api;
import com.example.pay_scope.client.model.Models.RatingDetails;
import com.example.pay_scope.client.model.Models.RatingDto;
import com.example.pay_scope.client.ui.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Экран «Мой рейтинг платёжной дисциплины» (UC-17): текущее значение и динамика, без истории задержек. */
public final class MyRatingView extends View {
    @Override public String title() { return "Мой рейтинг платёжной дисциплины"; }
    @Override public String navKey() { return "myRating"; }

    @Override
    public Node build() {
        VBox root = new VBox(14);
        load(root, Api::myRating, this::render);
        return root;
    }

    private Node render(RatingDetails d) {
        RatingDto cur = d.current();
        VBox left = Ui.card(Ui.cardTitle("Мой рейтинг"));
        left.setAlignment(Pos.TOP_CENTER);
        if (cur == null) {
            left.getChildren().add(Ui.muted("Рейтинг не рассчитан"));
        } else {
            Label score = Ui.label(String.valueOf(cur.score()), "big-score");
            score.setStyle("-fx-font-size:64px; -fx-text-fill:" + Labels.categoryColor(cur.category()) + ";");
            left.getChildren().addAll(score, Ui.muted("из 100"), Ui.categoryBadge(cur.category(), cur.categoryName()),
                    Ui.muted("Дата расчёта: " + Fmt.dateOf(cur.calculatedAt())));
        }
        left.setPrefWidth(300);
        left.setMinWidth(280);
        left.setMaxWidth(320);

        VBox right = Ui.card(Ui.cardTitle("Динамика рейтинга"));
        right.getChildren().add(d.dynamics().isEmpty() ? Ui.empty("Данных для графика пока нет")
                : Charts.ratingLine(d.dynamics(), cur != null && "LOW".equals(cur.category())));
        HBox.setHgrow(right, Priority.ALWAYS);

        Label text = new Label("Рейтинг рассчитывается по истории задержек оплаты: чем меньше количество и продолжительность "
                + "задержек по закрытым счетам, тем выше оценка. Значение обновляется при полной оплате счёта.");
        text.setWrapText(true);
        text.getStyleClass().add("muted");
        return new VBox(14, new HBox(14, left, right), Ui.card(Ui.cardTitle("Как формируется рейтинг"), text));
    }
}
