package com.example.pay_scope.Repositories.Invoice;

import com.example.pay_scope.Repositories.filter.InvoiceFilter;
import com.example.pay_scope.Repositories.projection.ClientDebt;
import com.example.pay_scope.Repositories.projection.ClientDelayStat;
import com.example.pay_scope.entities.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceRepositoryCustom {
    Page<Invoice> search(InvoiceFilter filter, Pageable pageable);
    BigDecimal sumBalance(InvoiceFilter filter);
    List<Invoice> findOverdue(LocalDate today, int limit);
    long countOverdue(LocalDate today);
    long markOverdue(LocalDate today);
    List<ClientDebt> debtByClient();
    List<ClientDelayStat> topClientsByAverageDelay(int limit);
}
