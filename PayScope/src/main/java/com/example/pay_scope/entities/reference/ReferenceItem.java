package com.example.pay_scope.entities.reference;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;

public abstract class ReferenceItem {
    @Id
    private ObjectId id;
    private String code;
    private String name;

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}