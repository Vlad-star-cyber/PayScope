package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;
import com.example.pay_scope.service.dto.Views.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Преобразование сущностей в объекты передачи данных с подстановкой наименований клиентов. */
@Component
@RequiredArgsConstructor
public class ViewMapper {

    private final ClientRepository clientRepository;
    private final DebtCalculationService debtCalculation;
    private final Clock clock;

    public Map<ObjectId, String> clientNames(Collection<ObjectId> ids) {
        Map<ObjectId, String> names = new HashMap<>();
        if (ids == null || ids.isEmpty()) return names;
        clientRepository.findAllById(new HashSet<>(ids)).forEach(c -> names.put(c.getId(), c.getName()));
        return names;
    }

    public List<InvoiceView> invoices(List<Invoice> invoices) {
        Map<ObjectId, String> names = clientNames(invoices.stream().map(Invoice::getClientId).toList());
        return invoices.stream().map(i -> invoice(i, names.getOrDefault(i.getClientId(), ""))).toList();
    }

    public InvoiceView invoice(Invoice i, String clientName) {
        return new InvoiceView(i.getId(), i.getDealId(), i.getClientId(), clientName,
                i.getAmount(), i.getPaidAmount(), i.getBalance(), i.getIssueDate(), i.getDueDate(),
                i.getStatus(), i.getStatus().getField(), i.getPaidDate(), currentDelay(i));
    }

    /**
     * Задержка для отображения: у оплаченного счёта – сохранённая (может быть ≤ 0),
     * у неоплаченного с истёкшим сроком – текущая просрочка на дату просмотра.
     */
    public Integer currentDelay(Invoice i) {
        if (i.getStatus() == InvoiceStatus.PAID) return i.getDelayDays();
        LocalDate today = LocalDate.now(clock);
        if (i.getBalance().signum() > 0 && i.getDueDate().isBefore(today)) {
            return debtCalculation.currentOverdueDays(i.getDueDate(), today);
        }
        return null;
    }
}
