package com.vitralux;

import com.vitralux.domain.*;
import com.vitralux.repository.*;
import com.vitralux.service.*;
import java.math.BigDecimal;
import java.net.URI;
import java.net.CookieManager;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.net.http.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=jdbc:h2:mem:compras-tests;MODE=MySQL;DB_CLOSE_DELAY=-1",
                      "VITRALUX_ADMIN_PASSWORD="})
@ActiveProfiles("test")
class ComprasInventarioTests {

    @Autowired private ProveedorService proveedorService;
    @Autowired private InventarioService inventarioService;
    @Autowired private CompraService compraService;
    @Autowired private MaterialRepository materialRepository;
    @Autowired private CompraRepository compraRepository;
    @Autowired private MovimientoInventarioRepository movimientoRepository;
    @Autowired private UsuarioService usuarioService;
    @LocalServerPort private int puerto;

    private Material material(String nombre, String inicial) {
        inventarioService.registrarMaterial(nombre, "metros", new BigDecimal(inicial), "prueba");
        return inventarioService.listar().stream()
                .filter(material -> material.getNombre().equals(nombre))
                .findFirst().orElseThrow();
    }

    private Proveedor proveedor() {
        Proveedor proveedor = new Proveedor();
        proveedor.setNombre("Proveedor " + UUID.randomUUID());
        proveedor.setTelefono("22000101");
        proveedor.setCorreo("proveedor@ejemplo.com");
        proveedorService.guardar(null, proveedor);
        return proveedorService.listar().stream()
                .filter(registro -> registro.getNombre().equals(proveedor.getNombre()))
                .findFirst().orElseThrow();
    }

    @Test
    void compraIngresaMaterialesUnaSolaVezYCalculaTotal() {
        Proveedor proveedor = proveedor();
        Material vidrio = material("Vidrio " + UUID.randomUUID(), "0");
        String solicitud = UUID.randomUUID().toString();

        Compra compra = compraService.registrar(proveedor.getId(), List.of(vidrio.getId()),
                List.of(new BigDecimal("2.500")), List.of(new BigDecimal("1000.00")),
                solicitud, "comprador");
        Compra repetida = compraService.registrar(proveedor.getId(), List.of(vidrio.getId()),
                List.of(new BigDecimal("2.500")), List.of(new BigDecimal("1000.00")),
                solicitud, "comprador");

        assertEquals(compra.getId(), repetida.getId());
        assertEquals(0, new BigDecimal("2500").compareTo(compra.getTotal()));
        assertEquals(0, new BigDecimal("2.500").compareTo(
                materialRepository.findById(vidrio.getId()).orElseThrow().getExistencia()));
        assertEquals(1, movimientoRepository.findAllByOrderByIdDesc().stream()
                .filter(movimiento -> movimiento.getMaterial().getId().equals(vidrio.getId())).count());
        assertEquals(1, compraService.buscar(compra.getId()).orElseThrow().getDetalles().size());
    }

    @Test
    void falloEnUnaEntradaRevierteCompraDetallesYTodosLosMovimientos() {
        Proveedor proveedor = proveedor();
        Material primero = material("Primero " + UUID.randomUUID(), "0");
        Material lleno = material("Lleno " + UUID.randomUUID(), "999999999999.999");
        long comprasAntes = compraRepository.count();
        long movimientosAntes = movimientoRepository.count();

        assertThrows(IllegalArgumentException.class, () -> compraService.registrar(
                proveedor.getId(), List.of(primero.getId(), lleno.getId()),
                List.of(BigDecimal.ONE, BigDecimal.ONE),
                List.of(BigDecimal.TEN, BigDecimal.TEN),
                UUID.randomUUID().toString(), "comprador"));

        assertEquals(comprasAntes, compraRepository.count());
        assertEquals(movimientosAntes, movimientoRepository.count());
        assertEquals(0, materialRepository.findById(primero.getId())
                .orElseThrow().getExistencia().signum());
    }

    @Test
    void salidasSimultaneasRespetanLaExistenciaDisponible() throws Exception {
        Material material = material("Concurrente " + UUID.randomUUID(), "10");
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> retirar = () -> {
                try {
                    inventarioService.mover(material.getId(), MovimientoInventario.Tipo.SALIDA,
                            new BigDecimal("7"), "Uso en fabricación", "produccion");
                    return true;
                } catch (IllegalArgumentException ex) {
                    return false;
                }
            };
            List<Future<Boolean>> resultados = executor.invokeAll(List.of(retirar, retirar));
            assertNotEquals(resultados.get(0).get(), resultados.get(1).get());
        }
        assertEquals(0, new BigDecimal("3").compareTo(
                materialRepository.findById(material.getId()).orElseThrow().getExistencia()));
    }

    private HttpResponse<String> get(HttpClient cliente, String ruta) throws Exception {
        return cliente.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + puerto + ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String csrf(String html) {
        var matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html);
        assertTrue(matcher.find(), "El formulario debe incluir protección CSRF.");
        return matcher.group(1);
    }

    private HttpResponse<String> post(HttpClient cliente, String ruta, String cuerpo) throws Exception {
        String token = csrf(get(cliente, ruta).body());
        return cliente.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + puerto + ruta))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo + "&_csrf=" + token)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void formularioRegistraCompraYDetalleConEntradaVisibleEnInventario() throws Exception {
        HttpClient cliente = ingresar(Rol.COMPRAS);
        Proveedor proveedor = proveedor();
        Material material = material("Formulario " + UUID.randomUUID(), "0");
        String html = get(cliente, "/compras/nueva").body();
        var solicitud = Pattern.compile("name=\"solicitud\"[^>]*value=\"([^\"]+)\"").matcher(html);
        assertTrue(solicitud.find());
        String cuerpo = "proveedorId=" + proveedor.getId() + "&materialId=" + material.getId()
                + "&cantidad=3.5&costo=1000&solicitud=" + solicitud.group(1);

        HttpResponse<String> creada = post(cliente, "/compras/nueva", cuerpo);
        assertEquals(302, creada.statusCode());
        String ubicacion = creada.headers().firstValue("location").orElseThrow();
        String ruta = URI.create(ubicacion).getPath();
        HttpResponse<String> detalle = get(cliente, ruta);
        assertEquals(200, detalle.statusCode());
        assertTrue(detalle.body().contains("3500.00"));
        HttpResponse<String> repetida = post(cliente, "/compras/nueva", cuerpo);
        assertEquals(ubicacion, repetida.headers().firstValue("location").orElseThrow());

        String motivo = URLEncoder.encode("Salida de prueba", StandardCharsets.UTF_8);
        HttpResponse<String> rechazada = post(cliente, "/inventario/movimiento",
                "materialId=" + material.getId() + "&tipo=SALIDA&cantidad=4&motivo=" + motivo);
        assertEquals(302, rechazada.statusCode());
        assertTrue(get(cliente, "/inventario/movimiento").body().contains("No hay existencias"));
        assertEquals(0, new BigDecimal("3.5").compareTo(
                materialRepository.findById(material.getId()).orElseThrow().getExistencia()));
    }

    private HttpClient ingresar(Rol rol) throws Exception {
        String correo = UUID.randomUUID() + "@ejemplo.com";
        usuarioService.registrar("Usuario de prueba", correo, "ClavePrueba123", rol);
        HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        String token = csrf(get(cliente, "/login").body());
        String cuerpo = "username=" + correo + "&password=ClavePrueba123&_csrf=" + token;
        HttpResponse<String> respuesta = cliente.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + puerto + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, respuesta.statusCode());
        assertFalse(respuesta.headers().firstValue("location").orElse("").contains("error"));
        return cliente;
    }

    @Test
    void vistasSeRenderizanYComprasRestringeRutasPorRol() throws Exception {
        HttpClient compras = ingresar(Rol.COMPRAS);
        String panel = get(compras, "/").body();
        assertTrue(panel.contains("Compras recientes"));
        assertFalse(panel.contains("href=\"/usuarios\""));
        for (String ruta : List.of("/proveedores", "/proveedores/nuevo", "/inventario",
                "/inventario/nuevo", "/inventario/movimiento", "/compras", "/compras/nueva")) {
            HttpResponse<String> respuesta = get(compras, ruta);
            assertEquals(200, respuesta.statusCode(), ruta);
        }
        assertEquals(403, get(compras, "/usuarios").statusCode());
        HttpClient vendedor = ingresar(Rol.VENDEDOR);
        assertEquals(403, get(vendedor, "/compras").statusCode());
        assertEquals(403, get(vendedor, "/inventario").statusCode());
        HttpClient administrador = ingresar(Rol.ADMINISTRADOR);
        assertEquals(200, get(administrador, "/proveedores").statusCode());
    }
}
