package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.ClientRating.ClientRatingRepository;
import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.Repositories.Invoice.InvoiceRepository;
import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.Repositories.projection.LatestClientRating;
import com.example.pay_scope.Repositories.reference.RefRatingCategoryRepository;
import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.ClientRating;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.entities.enums.RatingCategory;
import com.example.pay_scope.entities.reference.RefRatingCategory;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Views;
import com.example.pay_scope.service.rating.RatingScore;
import com.example.pay_scope.service.rating.RatingStrategy;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

/** Модуль «Расчёт рейтинга»: UC-10, UC-13, UC-17 (FR-25, FR-26, FR-31, FR-32, FR-36). */
@Service
@RequiredArgsConstructor
public class RatingService {

    private final ClientRatingRepository ratingRepository;
    private final InvoiceRepository invoiceRepository;
    private final ClientRepository clientRepository;
    private final RefRatingCategoryRepository categoryRepository;
    private final RatingStrategy strategy;
    private final DebtCalculationService debtCalculation;
    private final Clock clock;

    /**
     * UC-10: вызывается при полном погашении счёта в составе транзакции регистрации платежа.
     * Новое значение добавляется в историю, предыдущие сохраняются (FR-26).
     */
    @Transactional
    public Optional<Views.RatingChange> recalculate(ObjectId clientId) {
        List<Integer> delays = invoiceRepository.findByClientIdAndStatus(clientId, InvoiceStatus.PAID).stream()
                .map(Invoice::getDelayDays).filter(Objects::nonNull).toList();
        if (delays.isEmpty()) return Optional.empty();

        Integer previous = ratingRepository.findFirstByClientIdOrderByCalculatedAtDesc(clientId)
                .map(ClientRating::score).orElse(null);
        RatingScore s = strategy.calculate(delays);
        RatingCategory category = resolveCategory(s.score());
        ratingRepository.save(new ClientRating(null, clientId, s.score(), category, clock.instant(),
                s.paidInvoices(), s.delayedInvoices(), s.avgDelayDays(), strategy.name()));
        return Optional.of(new Views.RatingChange(previous, s.score(), category));
    }

    /** UC-13: текущие рейтинги всех клиентов с фильтром по значению и сортировкой. */
    public List<Views.RatingView> listLatest(AuthUser actor, Integer minScore, Integer maxScore, boolean ascending) {
        Access.requireAdmin(actor);
        return ratingRepository.findLatestForAllClients(minScore, maxScore, ascending).stream()
                .map(r -> new Views.RatingView(r.clientId(), r.clientName(), r.score(), r.category(),
                        r.category().getField(), r.calculatedAt(), r.delayedInvoicesCount(), r.avgDelayDays()))
                .toList();
    }

    /** UC-13: динамика рейтинга и история задержек по счетам выбранного клиента (FR-32). */
    public Views.RatingDetails details(AuthUser actor, ObjectId clientId) {
        Access.requireAdmin(actor);
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> BusinessException.notFound("Клиент не найден."));
        List<ClientRating> history = ratingRepository.findByClientIdOrderByCalculatedAtAsc(clientId);
        return new Views.RatingDetails(current(history, client), dynamics(history), delays(clientId));
    }

    /** UC-17: клиент видит только собственный рейтинг и его динамику, без истории задержек (FR-36). */
    public Views.RatingDetails myRating(AuthUser actor) {
        ObjectId clientId = Access.requireClient(actor);
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> BusinessException.notFound("Клиент не найден."));
        List<ClientRating> history = ratingRepository.findByClientIdOrderByCalculatedAtAsc(clientId);
        return new Views.RatingDetails(current(history, client), dynamics(history), List.of());
    }

    /** Средний текущий рейтинг по всем клиентам (для информационной панели); null, если рейтингов нет. */
    public Double averageScore() {
        List<LatestClientRating> all = ratingRepository.findLatestForAllClients(null, null, true);
        if (all.isEmpty()) return null;
        double avg = all.stream().mapToInt(LatestClientRating::score).average().orElse(0);
        return Math.round(avg * 10) / 10.0;
    }

    /* ---------- вспомогательные методы ---------- */

    /** Текущее значение – последнее по дате расчёта; null означает «Рейтинг не рассчитан». */
    private Views.RatingView current(List<ClientRating> history, Client client) {
        if (history.isEmpty()) return null;
        ClientRating r = history.get(history.size() - 1);
        return new Views.RatingView(client.getId(), client.getName(), r.score(), r.category(),
                r.category().getField(), r.calculatedAt(), r.delayedInvoicesCount(), r.avgDelayDays());
    }

    private List<Views.RatingPoint> dynamics(List<ClientRating> history) {
        return history.stream().map(r -> new Views.RatingPoint(r.calculatedAt(), r.score())).toList();
    }

    /** Погашенные счета – с фактической задержкой; неоплаченные просроченные – с текущей просрочкой. */
    private List<Views.DelayRecord> delays(ObjectId clientId) {
        LocalDate today = LocalDate.now(clock);
        List<Views.DelayRecord> result = new ArrayList<>();
        for (Invoice i : invoiceRepository.search(InvoiceFilter.ofClient(clientId), Pageable.unpaged())) {
            if (i.getStatus() == InvoiceStatus.PAID) {
                result.add(new Views.DelayRecord(i.getId(), i.getDueDate(), i.getPaidDate(), i.getDelayDays(),
                        i.getStatus(), i.getStatus().getField()));
            } else if (i.getBalance().signum() > 0 && i.getDueDate().isBefore(today)) {
                result.add(new Views.DelayRecord(i.getId(), i.getDueDate(), null,
                        debtCalculation.currentOverdueDays(i.getDueDate(), today),
                        i.getStatus(), i.getStatus().getField()));
            }
        }
        result.sort(Comparator.comparing(Views.DelayRecord::dueDate).reversed());
        return result;
    }

    /** Категория определяется по границам из справочника ref_rating_categories. */
    private RatingCategory resolveCategory(int score) {
        for (RefRatingCategory c : categoryRepository.findAll()) {
            if (c.getMinScore() != null && c.getMaxScore() != null
                    && score >= c.getMinScore() && score <= c.getMaxScore()) {
                return RatingCategory.valueOf(c.getCode());
            }
        }
        throw new IllegalStateException("Справочник категорий рейтинга не содержит категории для значения " + score);
    }
}
