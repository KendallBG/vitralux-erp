package com.vitralux;

import com.vitralux.domain.*;
import com.vitralux.repository.*;
import com.vitralux.service.*;
import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=jdbc:h2:mem:entrega-final;MODE=MySQL;DB_CLOSE_DELAY=-1",
                      "VITRALUX_ADMIN_PASSWORD="})
@ActiveProfiles("test")
class EntregaFinalTests {

    @Autowired private ClienteRepository clientes;
    @Autowired private ProductoRepository productos;
    @Autowired private CotizacionService cotizaciones;
    @Autowired private VentaService ventas;
    @Autowired private PagoService pagos;
    @Autowired private OrdenTrabajoService ordenes;
    @Autowired private InstalacionService instalaciones;
    @Autowired private InstalacionRepository instalacionesRepo;
    @Autowired private UsuarioService usuarios;
    @Autowired private UsuarioRepository usuariosRepo;
    @Autowired private ReporteService reportes;
    @Autowired private CotizacionPdfService pdf;
    @Autowired private PanelService panel;
    @LocalServerPort private int puerto;

    private Venta venta() {
        Cliente cliente = new Cliente();
        cliente.setNombre("Cliente de prueba");
        cliente.setTelefono("22000101");
        cliente.setCorreo("cliente@ejemplo.com");
        cliente.setDireccion("Dirección de prueba");
        clientes.saveAndFlush(cliente);
        Producto producto = new Producto();
        producto.setNombre("Ventana de aluminio");
        producto.setDescripcion("Ventana de prueba");
        producto.setPrecio(new BigDecimal("100.00"));
        producto.setTipo("PRODUCTO");
        productos.saveAndFlush(producto);
        Cotizacion cotizacion = cotizaciones.crear(cliente.getId(),
                List.of(producto.getId()), List.of(2));
        cotizaciones.resolver(cotizacion.getId(), Cotizacion.Estado.APROBADA);
        return ventas.generar(cotizacion.getId());
    }

    private Usuario usuario(Rol rol) {
        String correo = UUID.randomUUID() + "@ejemplo.com";
        usuarios.registrar("Cuenta de prueba", correo, "ClavePrueba123", rol);
        return usuariosRepo.findByCorreo(correo).orElseThrow();
    }

    private HttpResponse<String> get(HttpClient cliente, String ruta) throws Exception {
        return cliente.send(HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private String csrf(String html) {
        var matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html);
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    private HttpClient ingresar(Usuario usuario) throws Exception {
        HttpClient cliente = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        String token = csrf(get(cliente, "/login").body());
        HttpResponse<String> respuesta = enviar(cliente, "/login",
                "username=" + usuario.getCorreo() + "&password=ClavePrueba123&_csrf=" + token);
        assertEquals(302, respuesta.statusCode());
        assertFalse(respuesta.headers().firstValue("location").orElse("").contains("error"));
        return cliente;
    }

    private HttpResponse<String> enviar(HttpClient cliente, String ruta, String datos) throws Exception {
        return cliente.send(HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(datos)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(HttpClient cliente, String ruta, String datos) throws Exception {
        return enviar(cliente, ruta, datos + "&_csrf=" + csrf(get(cliente, "/").body()));
    }

    @Test
    void ordenAvanzaYDesapareceDePendientes() {
        OrdenTrabajo orden = ordenes.crear(venta().getId());
        assertTrue(ordenes.pendientes().stream().anyMatch(o -> o.getId().equals(orden.getId())));
        assertThrows(IllegalArgumentException.class,
                () -> ordenes.actualizar(orden.getId(), OrdenTrabajo.Estado.FINALIZADA));
        ordenes.actualizar(orden.getId(), OrdenTrabajo.Estado.EN_PROCESO);
        ordenes.actualizar(orden.getId(), OrdenTrabajo.Estado.FINALIZADA);
        assertFalse(ordenes.pendientes().stream().anyMatch(o -> o.getId().equals(orden.getId())));
        assertThrows(IllegalArgumentException.class,
                () -> ordenes.actualizar(orden.getId(), OrdenTrabajo.Estado.PENDIENTE));
    }

    @Test
    void panelMuestraDatosRealesYLosLogosSonPublicos() throws Exception {
        venta();
        PanelService.Resumen administrador = panel.consultar(Rol.ADMINISTRADOR, "admin@ejemplo.com");
        assertEquals(clientes.count(), administrador.indicadores().stream()
                .filter(indicador -> indicador.clave().equals("panel.customers"))
                .findFirst().orElseThrow().valor());
        PanelService.Resumen compras = panel.consultar(Rol.COMPRAS, "compras@ejemplo.com");
        assertTrue(compras.cotizaciones().isEmpty());
        assertTrue(compras.indicadores().stream()
                .noneMatch(indicador -> indicador.clave().equals("panel.customers")));
        HttpClient anonimo = HttpClient.newHttpClient();
        for (String ruta : List.of("/img/vitralux-logo.png", "/img/vitralux-simbolo.png")) {
            HttpResponse<String> imagen = get(anonimo, ruta);
            assertEquals(200, imagen.statusCode());
            assertTrue(imagen.headers().firstValue("content-type").orElse("").contains("image/png"));
        }
        String acceso = get(anonimo, "/login").body();
        assertTrue(acceso.contains("/img/vitralux-logo.png"));
    }

    @Test
    void instaladorSoloPuedeConsultarYModificarSusAsignaciones() throws Exception {
        OrdenTrabajo orden = ordenes.crear(venta().getId());
        Usuario asignado = usuario(Rol.INSTALADOR);
        Usuario otro = usuario(Rol.INSTALADOR);
        assertThrows(IllegalArgumentException.class,
                () -> instalaciones.programar(orden.getId(), asignado.getId(), LocalDate.now().minusDays(1)));
        instalaciones.programar(orden.getId(), asignado.getId(), LocalDate.now());
        Instalacion instalacion = instalaciones.listar(asignado.getCorreo(), false).getFirst();
        assertTrue(instalaciones.listar(otro.getCorreo(), false).isEmpty());
        assertThrows(AccessDeniedException.class, () -> instalaciones.actualizar(instalacion.getId(),
                Instalacion.Estado.EN_PROCESO, otro.getCorreo(), false));
        HttpClient cliente = ingresar(asignado);
        assertEquals(403, get(cliente, "/instalaciones/nueva").statusCode());
        assertEquals(200, get(cliente, "/instalaciones").statusCode());
        assertEquals(302, post(cliente, "/instalaciones/" + instalacion.getId() + "/estado",
                "estado=EN_PROCESO").statusCode());
        assertEquals(302, post(cliente, "/instalaciones/" + instalacion.getId() + "/estado",
                "estado=FINALIZADA").statusCode());
        assertEquals(Instalacion.Estado.FINALIZADA,
                instalaciones.listar(asignado.getCorreo(), false).getFirst().getEstado());
        assertEquals(403, post(ingresar(otro), "/instalaciones/" + instalacion.getId() + "/estado",
                "estado=EN_PROCESO").statusCode());
    }

    @Test
    void reportesCalculanAbonosSaldosYFiltranElPeriodo() {
        Venta venta = venta();
        pagos.registrar(venta.getId(), new BigDecimal("70.00"), Pago.Metodo.TRANSFERENCIA);
        ReporteService.Resumen resumen = reportes.consultar(LocalDate.now(), LocalDate.now(), true);
        ReporteService.Fila fila = resumen.filas().stream()
                .filter(f -> f.id().equals(venta.getId())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("130").compareTo(fila.saldo()));
        assertEquals(0, new BigDecimal("70").compareTo(fila.abonado()));
        assertTrue(reportes.consultar(LocalDate.now().plusDays(1), LocalDate.now().plusDays(2), false)
                .filas().isEmpty());
        pagos.registrar(venta.getId(), new BigDecimal("130"), Pago.Metodo.EFECTIVO);
        assertFalse(reportes.consultar(LocalDate.now(), LocalDate.now(), true).filas().stream()
                .anyMatch(f -> f.id().equals(venta.getId())));
        assertThrows(IllegalArgumentException.class, () ->
                reportes.consultar(LocalDate.now(), LocalDate.now().minusDays(1), false));
    }

    @Test
    void idiomaPersisteEntrePantallasYTodosLosModulosSeRenderizan() throws Exception {
        HttpClient cliente = ingresar(usuario(Rol.ADMINISTRADOR));
        String ingles = get(cliente, "/?lang=en").body();
        assertTrue(ingles.contains("Dashboard"));
        assertTrue(ingles.contains("Active installations"));
        assertTrue(get(cliente, "/clientes").body().contains("New customer"));
        for (String ruta : List.of("/ordenes", "/ordenes?pendientes=true", "/ordenes/nueva",
                "/instalaciones", "/instalaciones/nueva", "/reportes", "/usuarios/nuevo",
                "/clientes/nuevo", "/productos/nuevo", "/cotizaciones/nueva")) {
            HttpResponse<String> pantalla = get(cliente, ruta);
            assertEquals(200, pantalla.statusCode(), ruta);
            assertTrue(pantalla.body().contains("class=\"back-panel\""), ruta);
        }
        assertTrue(get(cliente, "/?lang=es").body().contains("Panel principal"));
        assertTrue(get(cliente, "/productos").body().contains("Nuevo registro"));
        assertEquals(403, get(ingresar(usuario(Rol.VENDEDOR)), "/reportes").statusCode());
    }

    @Test
    void pdfSeDescargaYContieneLaCotizacionCompleta() throws Exception {
        Venta venta = venta();
        Long cotizacionId = venta.getCotizacion().getId();
        byte[] contenido = pdf.generar(cotizacionId, java.util.Locale.ENGLISH);
        try (org.openpdf.text.pdf.PdfReader lector = new org.openpdf.text.pdf.PdfReader(contenido)) {
            assertTrue(lector.getNumberOfPages() >= 1);
            String texto = new org.openpdf.text.pdf.parser.PdfTextExtractor(lector).getTextFromPage(1);
            assertTrue(texto.contains("Quotation"));
            assertTrue(texto.contains("Ventana de aluminio"));
            assertTrue(texto.contains("200.00"));
            java.nio.file.Files.write(java.nio.file.Path.of("target/cotizacion-prueba.pdf"), contenido);
        }
        HttpClient cliente = ingresar(usuario(Rol.VENDEDOR));
        HttpResponse<byte[]> respuesta = cliente.send(HttpRequest.newBuilder(URI.create(
                "http://localhost:" + puerto + "/cotizaciones/" + cotizacionId + "/pdf")).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.headers().firstValue("content-type").orElse("").contains("application/pdf"));
        assertTrue(new String(respuesta.body(), 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF"));
    }

    private Producto productoLibre(String tipo) {
        Producto producto = new Producto();
        producto.setNombre("Registro para eliminar " + UUID.randomUUID());
        producto.setDescripcion("Registro de prueba del catálogo");
        producto.setPrecio(new BigDecimal("125.00"));
        producto.setTipo(tipo);
        return productos.saveAndFlush(producto);
    }

    @Test
    void eliminaCatalogoLibreYConservaCotizacionesYVentas() throws Exception {
        HttpClient administrador = ingresar(usuario(Rol.ADMINISTRADOR));
        for (String tipo : List.of("PRODUCTO", "SERVICIO")) {
            Producto libre = productoLibre(tipo);
            String ruta = "/productos/eliminar/" + libre.getId();
            String catalogo = get(administrador, "/productos").body();
            assertTrue(catalogo.contains(ruta));
            assertTrue(catalogo.contains("data-confirm="));
            HttpResponse<String> respuesta = post(administrador, ruta, "");
            assertEquals(302, respuesta.statusCode());
            assertTrue(respuesta.headers().firstValue("location").orElse("").endsWith("/productos"));
            assertFalse(productos.existsById(libre.getId()));
            String listado = get(administrador, "/productos").body();
            assertTrue(listado.contains("Registro eliminado del catálogo."));
            assertFalse(listado.contains(libre.getNombre()));
        }
        Producto asociado = productoLibre("PRODUCTO");
        Venta referencia = venta();
        Long clienteId = ventas.buscar(referencia.getId()).orElseThrow().getCliente().getId();
        Cotizacion cotizacion = cotizaciones.crear(clienteId, List.of(asociado.getId()), List.of(2));
        String rutaAsociado = "/productos/eliminar/" + asociado.getId();
        assertEquals(302, post(administrador, rutaAsociado, "").statusCode());
        assertTrue(productos.existsById(asociado.getId()));
        assertTrue(get(administrador, "/productos").body().contains("asociado a cotizaciones o ventas"));
        assertEquals(0, new BigDecimal("250.00").compareTo(
                cotizaciones.buscar(cotizacion.getId()).orElseThrow().getTotal()));
        cotizaciones.resolver(cotizacion.getId(), Cotizacion.Estado.APROBADA);
        Venta venta = ventas.generar(cotizacion.getId());
        get(administrador, "/productos?lang=en");
        assertEquals(302, post(administrador, rutaAsociado, "").statusCode());
        assertTrue(get(administrador, "/productos").body().contains("linked to quotations or sales"));
        assertTrue(productos.existsById(asociado.getId()));
        assertTrue(ventas.buscar(venta.getId()).isPresent());
        assertEquals(200, get(administrador, "/cotizaciones/" + cotizacion.getId()).statusCode());
    }

    @Test
    void eliminacionCatalogoExigeAdministradorPostYCsrf() throws Exception {
        Producto producto = productoLibre("PRODUCTO");
        String ruta = "/productos/eliminar/" + producto.getId();
        HttpClient administrador = ingresar(usuario(Rol.ADMINISTRADOR));
        assertEquals(405, get(administrador, ruta).statusCode());
        assertEquals(403, enviar(administrador, ruta, "").statusCode());
        HttpClient vendedor = ingresar(usuario(Rol.VENDEDOR));
        assertFalse(get(vendedor, "/productos").body().contains(ruta));
        assertEquals(403, post(vendedor, ruta, "").statusCode());
        assertEquals(403, post(ingresar(usuario(Rol.COMPRAS)), ruta, "").statusCode());
        assertTrue(productos.existsById(producto.getId()));
        assertEquals(404, post(administrador, "/productos/eliminar/" + Long.MAX_VALUE, "").statusCode());
    }

    @Test
    void eliminaClienteLibreYProtegeClienteConCotizacion() throws Exception {
        Venta venta = venta();
        Long id = ventas.buscar(venta.getId()).orElseThrow().getCliente().getId();
        HttpClient administrador = ingresar(usuario(Rol.ADMINISTRADOR));
        assertEquals(302, post(administrador, "/clientes/eliminar/" + id, "").statusCode());
        assertTrue(clientes.existsById(id));
        assertTrue(get(administrador, "/clientes").body().contains("registros asociados"));
        Cliente libre = new Cliente();
        libre.setNombre("Cliente libre");
        libre.setTelefono("22000101");
        libre.setCorreo("libre@ejemplo.com");
        libre.setDireccion("San José");
        clientes.saveAndFlush(libre);
        assertEquals(302, post(administrador, "/clientes/eliminar/" + libre.getId(), "").statusCode());
        assertFalse(clientes.existsById(libre.getId()));
    }
}
