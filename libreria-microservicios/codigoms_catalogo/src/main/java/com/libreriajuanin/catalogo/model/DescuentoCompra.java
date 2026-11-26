package com.libreriajuanin.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class DescuentoCompra {
    @Id
    @Column(length = 36)
    private String intento;

    @Lob
    @Column(nullable = false)
    private String cantidades;

    protected DescuentoCompra() {}

    public DescuentoCompra(String intento, String cantidades) {
        this.intento = intento;
        this.cantidades = cantidades;
    }
}
