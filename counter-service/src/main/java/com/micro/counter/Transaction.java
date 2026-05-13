package com.micro.counter;

import jakarta.persistence.*;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @Column(length = 36)
    private String uuid;

    @Column(nullable = false)
    private String message;

    protected Transaction() {}

    public Transaction(String uuid, String message) {
        this.uuid = uuid;
        this.message = message;
    }

    public String getUuid()    { return uuid; }
    public String getMessage() { return message; }
}
