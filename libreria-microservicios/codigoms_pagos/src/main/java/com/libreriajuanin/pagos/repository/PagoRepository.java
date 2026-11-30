package com.libreriajuanin.pagos.repository;

import com.libreriajuanin.pagos.model.Pago;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Para no cobrar dos veces la misma compra cuando el cliente reintenta el checkout. */
    Optional<Pago> findFirstByReferenciaOrderByIdDesc(String referencia);
}
