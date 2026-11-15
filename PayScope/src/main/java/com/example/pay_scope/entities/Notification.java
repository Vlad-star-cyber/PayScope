package com.example.pay_scope.entities;

import com.example.pay_scope.entities.enums.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;

@Document("notifications")
@Getter
@Setter
@AllArgsConstructor
public class Notification {

    @Id
    private ObjectId id;
    private ObjectId clientId;
    private ObjectId paymentId;
    private ObjectId invoiceId;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal paymentAmount;
    private InvoiceStatus invoiceStatus;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal balance;
    private boolean isRead;
    private Instant createdAt;
    private Instant readAt;
}

