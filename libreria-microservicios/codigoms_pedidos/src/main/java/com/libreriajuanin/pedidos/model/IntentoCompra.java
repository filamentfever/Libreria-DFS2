package com.libreriajuanin.pedidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class IntentoCompra implements org.springframework.data.domain.Persistable<String> {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private Long carritoId;

    protected IntentoCompra() {}

    public IntentoCompra(String id, Long carritoId) {
        this.id = id;
        this.carritoId = carritoId;
    }

    @Override
    public String getId() { return id; }

    @Override
    public boolean isNew() { return true; }

    public Long getCarritoId() {
        return carritoId;
    }
}
