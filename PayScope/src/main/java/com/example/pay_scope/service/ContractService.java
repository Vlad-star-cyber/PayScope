package com.example.pay_scope.service;

import com.example.pay_scope.Repositories.Client.ClientRepository;
import com.example.pay_scope.Repositories.Contract.ContractRepository;
import com.example.pay_scope.Repositories.DealRepository;
import com.example.pay_scope.entities.Contract;
import com.example.pay_scope.entities.enums.AuditAction;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;
import com.example.pay_scope.service.dto.Commands.ContractData;

import java.util.List;

/** UC-04 «Управлять договорами» (FR-07, FR-08); просмотр договоров клиентом (FR-35). */
@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;
    private final ClientRepository clientRepository;
    private final DealRepository dealRepository;
    private final AuditService audit;

    public Contract create(AuthUser actor, ContractData d) {
        Access.requireAdmin(actor);
        Validation.required(d, "contract", "Договор");
        ObjectId clientId = Validation.required(d.clientId(), "clientId", "Клиент");
        if (!clientRepository.existsById(clientId)) {
            throw BusinessException.notFound("Клиент не найден.");
        }
        String number = Validation.requiredText(d.number(), "number", "Номер договора", 50);
        Validation.required(d.date(), "date", "Дата договора");
        Validation.required(d.paymentMethod(), "paymentMethod", "Способ оплаты");
        if (contractRepository.existsByNumber(number)) {
            throw BusinessException.validation("number",
                    "Договор с номером «" + number + "» уже существует. Укажите другой номер.");
        }
        Contract c = contractRepository.save(new Contract(null, clientId, number, d.date(), d.paymentMethod()));
        audit.log(actor, AuditAction.CREATE, "Contract", c.getId(), "Добавлен договор " + number);
        return c;
    }

    /** Клиент договора не изменяется: договор нельзя переоформить на другого клиента. */
    public Contract update(AuthUser actor, ObjectId id, ContractData d) {
        Access.requireAdmin(actor);
        Validation.required(d, "contract", "Договор");
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Договор не найден."));
        String number = Validation.requiredText(d.number(), "number", "Номер договора", 50);
        Validation.required(d.date(), "date", "Дата договора");
        Validation.required(d.paymentMethod(), "paymentMethod", "Способ оплаты");
        if (!number.equals(c.getNumber()) && contractRepository.existsByNumber(number)) {
            throw BusinessException.validation("number",
                    "Договор с номером «" + number + "» уже существует. Укажите другой номер.");
        }
        c.setNumber(number);
        c.setDate(d.date());
        c.setPaymentMethod(d.paymentMethod());
        c = contractRepository.save(c);
        audit.log(actor, AuditAction.UPDATE, "Contract", id, "Изменён договор " + number);
        return c;
    }

    /** FR-07: удаление договора со сделками запрещено. */
    public void delete(AuthUser actor, ObjectId id) {
        Access.requireAdmin(actor);
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Договор не найден."));
        if (dealRepository.existsByContractId(id)) {
            throw BusinessException.conflict("Договор «" + c.getNumber() + "» нельзя удалить: по нему есть сделки.");
        }
        contractRepository.deleteById(id);
        audit.log(actor, AuditAction.DELETE, "Contract", id, "Удалён договор " + c.getNumber());
    }

    /** Администратор видит любой договор, клиент – только собственный (отбор по владельцу в запросе к данным). */
    public Contract get(AuthUser actor, ObjectId id) {
        ObjectId scope = Access.clientScope(actor);
        return (scope == null ? contractRepository.findById(id) : contractRepository.findByIdAndClientId(id, scope))
                .orElseThrow(() -> BusinessException.notFound("Договор не найден."));
    }

    /** Для клиента параметр clientId игнорируется: возвращаются договоры его клиента. */
    public List<Contract> listByClient(AuthUser actor, ObjectId clientId) {
        ObjectId scope = Access.clientScope(actor);
        ObjectId target = scope != null ? scope : Validation.required(clientId, "clientId", "Клиент");
        return contractRepository.findByClientIdOrderByDateDesc(target);
    }
}
