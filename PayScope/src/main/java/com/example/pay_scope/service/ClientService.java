package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.Repositories.Contract.ContractRepository;
import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Commands;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ClientService {

    private static final Pattern UNP = Pattern.compile("^[0-9]{9}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+()\\-\\s]{5,30}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final ClientRepository clientRepository;
    private final ContractRepository contractRepository;
    private final AuditService audit;
    private final Clock clock;

    public Client create(AuthUser actor, Commands.ClientData d) {
        Access.requireAdmin(actor);
        Client client = new Client(null, null, null, null, null, null, null, clock.instant());
        apply(client, d);
        if (clientRepository.existsByUnp(client.getUnp())) {
            throw BusinessException.validation("unp",
                    "Клиент с УНП " + client.getUnp() + " уже существует. Проверьте УНП или найдите клиента в списке.");
        }
        client = clientRepository.save(client);
        audit.log(actor, AuditAction.CREATE, "Client", client.getId(), "Добавлен клиент " + client.getName());
        return client;
    }

    public Client update(AuthUser actor, ObjectId id, Commands.ClientData d) {
        Access.requireAdmin(actor);
        Client client = get(actor, id);
        apply(client, d);
        clientRepository.findByUnp(client.getUnp()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw BusinessException.validation("unp", "Клиент с УНП " + other.getUnp() + " уже существует.");
            }
        });
        client = clientRepository.save(client);
        audit.log(actor, AuditAction.UPDATE, "Client", id, "Изменена карточка клиента " + client.getName());
        return client;
    }

    /** FR-07: удаление клиента с договорами запрещено. */
    public void delete(AuthUser actor, ObjectId id) {
        Access.requireAdmin(actor);
        Client client = get(actor, id);
        if (contractRepository.existsByClientId(id)) {
            throw BusinessException.conflict(
                    "Клиента «" + client.getName() + "» нельзя удалить: у него есть договоры.");
        }
        clientRepository.deleteById(id);
        audit.log(actor, AuditAction.DELETE, "Client", id, "Удалён клиент " + client.getName());
    }

    public Client get(AuthUser actor, ObjectId id) {
        Access.requireAdmin(actor);
        return clientRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Клиент не найден."));
    }

    /** Поиск по наименованию или УНП; пустой запрос возвращает все карточки. */
    public Page<Client> search(AuthUser actor, String query, Pageable pageable) {
        Access.requireAdmin(actor);
        if (query == null || query.isBlank()) return clientRepository.findAll(pageable);
        String q = query.trim();
        return clientRepository.findByNameContainingIgnoreCaseOrUnpContaining(q, q, pageable);
    }

    /** Все клиенты по алфавиту – для выпадающих списков. */
    public List<Client> listAll(AuthUser actor) {
        Access.requireAdmin(actor);
        return clientRepository.findAll(Sort.by("name"));
    }

    private void apply(Client c, Commands.ClientData d) {
        Validation.required(d, "client", "Клиент");
        c.setName(Validation.requiredText(d.name(), "name", "Наименование", 200));
        String unp = Validation.requiredText(d.unp(), "unp", "УНП", 9);
        if (!UNP.matcher(unp).matches()) {
            throw BusinessException.validation("unp", "УНП должен состоять ровно из 9 цифр.");
        }
        c.setUnp(unp);
        c.setContactPerson(Validation.optionalText(d.contactPerson(), "contactPerson", "Контактное лицо", 150));
        c.setPhone(matching(Validation.optionalText(d.phone(), "phone", "Телефон", 30), PHONE, "phone",
                "Телефон может содержать цифры, пробелы и знаки + ( ) -."));
        c.setEmail(matching(Validation.optionalText(d.email(), "email", "Email", 100), EMAIL, "email",
                "Укажите email в формате name@domain.by."));
        c.setAddress(Validation.optionalText(d.address(), "address", "Адрес", 300));
    }

    private String matching(String value, Pattern p, String field, String message) {
        if (value != null && !p.matcher(value).matches()) throw BusinessException.validation(field, message);
        return value;
    }
}
