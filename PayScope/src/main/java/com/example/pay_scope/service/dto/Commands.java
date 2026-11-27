package com.example.pay_scope.service.dto;

import com.example.pay_scope.entities.enums.BankResult;
import com.example.pay_scope.entities.enums.PaymentMethod;
import com.example.pay_scope.entities.enums.Role;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Входные объекты передачи данных (паттерн «Объект передачи данных»). */
public final class Commands {
    private Commands() {}

    public record CreateUser(String login, String password, Role role, ObjectId clientId) {}

    public record ClientData(String name, String unp, String contactPerson,
                             String phone, String email, String address) {}

    public record ContractData(ObjectId clientId, String number, LocalDate date, PaymentMethod paymentMethod) {}

    public record DealData(ObjectId contractId, LocalDate date, String description) {}

    public record IssueInvoice(ObjectId dealId, BigDecimal amount, LocalDate issueDate, LocalDate dueDate) {}

    /** Данные формы «Регистрация платежа» (по выписке банка). clientId необязателен: берётся из счёта. */
    public record RegisterPayment(ObjectId clientId, ObjectId invoiceId, String bankOperationNumber,
                                  BigDecimal amount, LocalDate paymentDate, BankResult bankResult) {}
}
