package com.libreriajuanin.pedidos.repository;

import com.libreriajuanin.pedidos.model.IntentoCompra;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntentoCompraRepository extends JpaRepository<IntentoCompra, String> {
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from IntentoCompra i where i.id = :id")
    void eliminarPorId(@org.springframework.data.repository.query.Param("id") String id);
}
