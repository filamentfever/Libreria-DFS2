package com.libreriajuanin.catalogo.service;

import static org.assertj.core.api.Assertions.assertThat;
import com.libreriajuanin.catalogo.TestDataFactory;
import com.libreriajuanin.catalogo.dto.FiltroCatalogo;
import com.libreriajuanin.catalogo.dto.PaginaDTO;
import com.libreriajuanin.catalogo.dto.ProductoDTO;
import com.libreriajuanin.catalogo.model.Producto;
import com.libreriajuanin.catalogo.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "eureka.client.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:catalogo-test;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class CatalogoPaginadoTest {
    @Autowired ProductoRepository productoRepository;
    @Autowired ProductoService productoService;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    private Producto cuaderno;
    private Producto lapiz;
    private Producto resma;
    private Producto libro;
    private Producto estuche;

    @BeforeEach
    void datos() {
        productoRepository.deleteAllInBatch();
        cuaderno = TestDataFactory.unProducto(1L, "Cuaderno Miku", "Cuadernos", "Universitarios", "Torre", "19990", 12, "Celeste,Turquesa", 5);
        lapiz = TestDataFactory.unProducto(2L, "Lápiz mina", "Lápices", "Grafito", "Faber-Castell", "12500", 3, "Negro,Gris", 40);
        resma = TestDataFactory.unProducto(3L, "Resma de hojas", "Papeles", "Resmas", "Proarte", "8990", 25, "Blanco", 60);
        libro = TestDataFactory.unProducto(4L, "Libro", "Libros", "Literatura", "Editorial Aura", "24000", 8, "", 10);
        estuche = TestDataFactory.unProducto(5L, "Estuche", "Accesorios", "Estuches", "Proarte", "15750", 7, " Rosado , Negro ", 90);
        for (Producto producto : List.of(cuaderno, lapiz, resma, libro, estuche)) {
            producto.setId(null);
            productoRepository.saveAndFlush(producto);
        }
    }

    // ----------------------------------------------------- listar y filtros

    @Test
    void listar_sinFiltros_devuelveTodosLosActivos() {

        PaginaDTO<ProductoDTO> pagina = productoService.listar(new FiltroCatalogo());

        assertThat(pagina.getItems()).hasSize(5);
        assertThat(pagina.getTotal()).isEqualTo(5);
        assertThat(pagina.isSinResultados()).isFalse();
    }

    @Test
    void listar_filtraPorCategoria() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setCategoria("Accesorios");

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.getItems()).hasSize(1);
        assertThat(pagina.getItems().get(0).getNombre()).isEqualTo("Estuche");
    }

    @Test
    void listar_filtraPorSubcategoria() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setCategoria("Lápices");
        f.setSubcategoria("Grafito");

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.getItems()).hasSize(1);
        assertThat(pagina.getItems().get(0).getSubcategoria()).isEqualTo("Grafito");
    }

    @Test
    void listar_busquedaIgnoraMayusculasYTildes() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setBuscar("LÁPIZ");

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.getItems()).hasSize(1);
        assertThat(pagina.getItems().get(0).getNombre()).isEqualTo("Lápiz mina");
    }

    @Test
    void listar_filtraPorRangoDePrecio() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setPrecioMin(new BigDecimal("10000"));
        f.setPrecioMax(new BigDecimal("20000"));

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.getItems()).hasSize(3); // cuaderno, lápiz y estuche
        assertThat(pagina.getItems()).allMatch(p -> p.getPrecio().compareTo(new BigDecimal("10000")) >= 0
                && p.getPrecio().compareTo(new BigDecimal("20000")) <= 0);
    }

    @Test
    void listar_filtraPorMarcaYPorColor() {
        FiltroCatalogo porMarca = new FiltroCatalogo();
        porMarca.setMarcas(List.of("Proarte"));
        FiltroCatalogo porColor = new FiltroCatalogo();
        porColor.setColores(List.of("Rosado"));

        assertThat(productoService.listar(porMarca).getItems()).hasSize(2); // resma y estuche
        assertThat(productoService.listar(porColor).getItems()).hasSize(1);
    }

    @Test
    void listar_ordenaPorPrecioAscendenteYDescendente() {
        FiltroCatalogo asc = new FiltroCatalogo();
        asc.setOrden("precio-asc");
        FiltroCatalogo desc = new FiltroCatalogo();
        desc.setOrden("precio-desc");

        List<ProductoDTO> ascendente = productoService.listar(asc).getItems();
        List<ProductoDTO> descendente = productoService.listar(desc).getItems();

        assertThat(ascendente.get(0).getNombre()).isEqualTo("Resma de hojas");
        assertThat(descendente.get(0).getNombre()).isEqualTo("Libro");
    }

    @Test
    void listar_ordenaPorNombre() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setOrden("nombre-asc");

        List<ProductoDTO> items = productoService.listar(f).getItems();

        assertThat(items.get(0).getNombre()).isEqualTo("Cuaderno Miku");
        assertThat(items.get(items.size() - 1).getNombre()).isEqualTo("Resma de hojas");
    }

    @Test
    void listar_paginaLosResultados() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setTamano(2);
        f.setPagina(2);

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.getItems()).hasSize(2);
        assertThat(pagina.getPagina()).isEqualTo(2);
        assertThat(pagina.getTotalPaginas()).isEqualTo(3);
        assertThat(pagina.isHayMas()).isTrue();
    }

    @Test
    void listar_sinCoincidencias_avisaConMensaje() {
        FiltroCatalogo f = new FiltroCatalogo();
        f.setBuscar("zzzzzz");

        PaginaDTO<ProductoDTO> pagina = productoService.listar(f);

        assertThat(pagina.isSinResultados()).isTrue();
        assertThat(pagina.getItems()).isEmpty();
        assertThat(pagina.getMensaje()).contains("No se encontraron resultados");
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void descuentoPorLoteRevierteLosCambiosSiUnArticuloNoTieneStock() {
        long primero = cuaderno.getId();
        long segundo = lapiz.getId();
        String intento = java.util.UUID.randomUUID().toString();
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> productoService.descontarLote(java.util.Map.of(primero, 1, segundo, 100), intento))
                .isInstanceOf(com.libreriajuanin.catalogo.exception.ReglaNegocioException.class);
        assertThat(productoRepository.findById(primero).orElseThrow().getStock()).isEqualTo(12);
        String consulta = "select count(*) from descuento_compra where intento = ?";
        assertThat(jdbc.queryForObject(consulta, Integer.class, intento)).isZero();

        productoService.descontarLote(java.util.Map.of(primero, 1, segundo, 1), intento);
        assertThat(productoRepository.findById(primero).orElseThrow().getStock()).isEqualTo(11);
        assertThat(jdbc.queryForObject(consulta, Integer.class, intento)).isEqualTo(1);
    }
}
