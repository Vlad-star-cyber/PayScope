package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Contract.ContractRepository;
import com.example.pay_scope.Repositories.DealRepository;
import com.example.pay_scope.Repositories.Invoice.InvoiceRepository;
import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.Deal;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import com.example.pay_scope.service.dto.Commands.DealData;

import java.util.List;

/** UC-05 «Регистрировать сделки» (FR-09). */
@Service
@RequiredArgsConstructor
public class DealService {

    private final DealRepository dealRepository;
    private final ContractRepository contractRepository;
    private final InvoiceRepository invoiceRepository;
    private final AuditService audit;

    public Deal create(AuthUser actor, DealData d) {
        Access.requireAdmin(actor);
        Validation.required(d, "deal", "Сделка");
        ObjectId contractId = Validation.required(d.contractId(), "contractId", "Договор");
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> BusinessException.notFound("Договор не найден."));
        checkFields(d, contract);
        Deal deal = dealRepository.save(new Deal(null, contractId, d.date(),
                Validation.requiredText(d.description(), "description", "Описание", 500)));
        audit.log(actor, AuditAction.CREATE, "Deal", deal.getId(), "Зарегистрирована сделка по договору " + contract.getNumber());
        return deal;
    }

    public Deal update(AuthUser actor, ObjectId id, DealData d) {
        Access.requireAdmin(actor);
        Validation.required(d, "deal", "Сделка");
        Deal deal = dealRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Сделка не найдена."));
        Contract contract = contractRepository.findById(deal.getContractId())
                .orElseThrow(() -> BusinessException.notFound("Договор не найден."));
        checkFields(d, contract);
        deal.setDate(d.date());
        deal.setDescription(Validation.requiredText(d.description(), "description", "Описание", 500));
        deal = dealRepository.save(deal);
        audit.log(actor, AuditAction.UPDATE, "Deal", id, "Изменена сделка");
        return deal;
    }

    /** По сделке со счетами удаление запрещено (UC-05, альтернативный сценарий 1б). */
    public void delete(AuthUser actor, ObjectId id) {
        Access.requireAdmin(actor);
        if (!dealRepository.existsById(id)) throw BusinessException.notFound("Сделка не найдена.");
        if (invoiceRepository.existsByDealId(id)) {
            throw BusinessException.conflict("Сделку нельзя удалить: по ней выставлены счета.");
        }
        dealRepository.deleteById(id);
        audit.log(actor, AuditAction.DELETE, "Deal", id, "Удалена сделка");
    }

    /** Клиент видит сделки только собственных договоров. */
    public List<Deal> listByContract(AuthUser actor, ObjectId contractId) {
        ObjectId scope = Access.clientScope(actor);
        if (scope != null && contractRepository.findByIdAndClientId(contractId, scope).isEmpty()) {
            throw BusinessException.notFound("Договор не найден.");
        }
        return dealRepository.findByContractIdOrderByDateDesc(contractId);
    }

    private void checkFields(DealData d, Contract contract) {
        Validation.required(d.date(), "date", "Дата сделки");
        if (d.date().isBefore(contract.getDate())) {
            throw BusinessException.validation("date", "Дата сделки не может быть раньше даты договора ("
                    + contract.getDate() + ").");
        }
    }
}