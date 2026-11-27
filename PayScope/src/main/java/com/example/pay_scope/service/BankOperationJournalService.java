package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.BankOperationJournal.BankOperationJournalRepository;
import com.example.pay_scope.Repositories.User.UserRepository;
import com.example.pay_scope.Repositories.filter.JournalFilter;
import com.example.pay_scope.entities.BankOperationJournalEntry;
import com.example.pay_scope.entities.User;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Views;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BankOperationJournalService {

    private final BankOperationJournalRepository journalRepository;
    private final UserRepository userRepository;
    private final ViewMapper mapper;

    public Page<Views.JournalView> search(AuthUser actor, JournalFilter filter, Pageable pageable) {
        Access.requireAdmin(actor);
        Page<BankOperationJournalEntry> page =
                journalRepository.search(filter == null ? JournalFilter.none() : filter, pageable);

        Map<ObjectId, String> clients = mapper.clientNames(page.getContent().stream()
                .map(e -> e.clientId()).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<ObjectId, String> logins = new HashMap<>();
        userRepository.findAllById(page.getContent().stream().map(e -> e.userId()).collect(Collectors.toSet()))
                .forEach((User u) -> logins.put(u.getId(), u.getLogin()));

        return page.map(e -> new Views.JournalView(e.id(), e.createdAt(), e.userId(),
                logins.getOrDefault(e.userId(), ""), e.clientId(),
                e.clientId() == null ? null : clients.getOrDefault(e.clientId(), ""),
                e.invoiceId(), e.bankOperationNumber(), e.amount(), e.paymentDate(),
                e.bankResult(), e.bankResult().getField(), e.reason(), e.reason().getField(), e.reasonText()));
    }
}
