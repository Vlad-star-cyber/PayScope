package com.example.pay_scope.controllers;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.ClientService;
import com.example.pay_scope.service.dto.Commands.ClientData;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** UC-03 «Управлять клиентами» (FR-06, FR-07). */
@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    /** Поиск по наименованию или УНП; без параметра query возвращает все карточки. */
    @GetMapping
    public Page<Client> search(@AuthenticationPrincipal AuthUser actor,
                               @RequestParam(required = false) String query,
                               @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return clientService.search(actor, query, pageable);
    }

    /** Все клиенты по алфавиту – для выпадающих списков. */
    @GetMapping("/all")
    public List<Client> listAll(@AuthenticationPrincipal AuthUser actor) {
        return clientService.listAll(actor);
    }

    @GetMapping("/{id}")
    public Client get(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        return clientService.get(actor, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Client create(@AuthenticationPrincipal AuthUser actor, @RequestBody ClientData data) {
        return clientService.create(actor, data);
    }

    @PutMapping("/{id}")
    public Client update(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id,
                         @RequestBody ClientData data) {
        return clientService.update(actor, id, data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        clientService.delete(actor, id);
    }
}