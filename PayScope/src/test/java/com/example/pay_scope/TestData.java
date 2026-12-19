package com.example.pay_scope;

import com.example.pay_scope.entities.Client;
import com.example.pay_scope.entities.Invoice;
import com.example.pay_scope.entities.Payment;
import com.example.pay_scope.entities.enums.BankResult;
import com.example.pay_scope.entities.enums.InvoiceStatus;
import com.example.pay_scope.entities.enums.Role;
import com.example.pay_scope.exception.BusinessException;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.dto.Commands.RegisterPayment;
import com.example.pay_scope.service.dto.Views.InvoiceView;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Общие тестовые данные: фиксированные часы, пользователи, типовые сущности и проверки. */
public final class TestData {
    private TestData() {}

    /** Фиксированный момент времени: 15.06.2026, 12:00 по Минску. */
    public static final Instant NOW = Instant.parse("2026-06-15T09:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneId.of("Europe/Minsk"));
    public static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    public static AuthUser admin() {
        return new AuthUser(new ObjectId(), "admin", Role.ADMIN, null);
    }

    public static AuthUser clientUser(ObjectId clientId) {
        return new AuthUser(new ObjectId(), "client", Role.CLIENT, clientId);
    }

    public static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    public static Client client(ObjectId id, String name) {
        return new Client(id, name, "123456789", null, null, null, null, NOW);
    }

    public static Invoice invoice(ObjectId clientId, String amount, String paid, String balance,
                                  LocalDate dueDate, InvoiceStatus status) {
        return new Invoice(new ObjectId(), new ObjectId(), clientId, money(amount), money(paid), money(balance),
                TODAY.minusDays(30), dueDate, status, null, null);
    }

    public static Payment payment(ObjectId invoiceId, ObjectId clientId, String amount, LocalDate date) {
        return new Payment(new ObjectId(), invoiceId, clientId, "OP-" + new ObjectId().toHexString().substring(0, 8),
                money(amount), date, new ObjectId(), NOW);
    }

    public static RegisterPayment registerPayment(ObjectId invoiceId, String amount, LocalDate date) {
        return new RegisterPayment(null, invoiceId, "OP-0001", money(amount), date, BankResult.PROCESSED);
    }

    public static InvoiceView invoiceView(ObjectId clientId) {
        return new InvoiceView(new ObjectId(), new ObjectId(), clientId, "ООО Ромашка",
                money("1000.00"), money("0.00"), money("1000.00"), TODAY.minusDays(10), TODAY.plusDays(10),
                InvoiceStatus.UNPAID, InvoiceStatus.UNPAID.getField(), null, null);
    }

    /** Сравнение денежных сумм без учёта масштаба. */
    public static void assertMoney(String expected, BigDecimal actual) {
        assertTrue(actual != null && new BigDecimal(expected).compareTo(actual) == 0,
                "ожидалось " + expected + ", получено " + actual);
    }

    public static BusinessException assertBusiness(BusinessException.Type type, Executable action) {
        BusinessException e = assertThrows(BusinessException.class, action);
        assertEquals(type, e.getType());
        return e;
    }

    public static BusinessException assertValidation(String field, Executable action) {
        BusinessException e = assertBusiness(BusinessException.Type.VALIDATION, action);
        assertTrue(e.getFieldErrors().containsKey(field),
                "ожидалась ошибка поля «" + field + "», получено: " + e.getFieldErrors());
        return e;
    }
}
