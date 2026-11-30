package com.libreriajuanin.catalogo.repository;

import com.libreriajuanin.catalogo.model.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {

    List<Producto> findByActivoTrue();

    // Bloqueo pesimista nativo: Hibernate genera "FOR UPDATE OF p1_0" con @Lock + JPQL,
    // sintaxis que MariaDB/MySQL no acepta. El SQL nativo evita ese error.
    @Query(value = "select * from productos where id = :id for update", nativeQuery = true)
    Optional<Producto> buscarParaStock(@Param("id") Long id);

    Optional<Producto> findBySlugAndActivoTrue(String slug);

    Optional<Producto> findBySkuIgnoreCase(String sku);

    boolean existsBySlug(String slug);
}
