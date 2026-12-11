# VITRALUX ERP

Aplicación web para gestionar clientes, catálogo, cotizaciones, ventas, pagos,
órdenes de trabajo, proveedores, compras, materiales, instalaciones y reportes de una empresa de vidrio y aluminio.

## Tecnologías y estructura

Java con compilación configurada para Java 21, Spring Boot 4.1.2, Spring MVC,
Spring Data JPA, Hibernate, MySQL, Spring Security, Thymeleaf y Bootstrap.

| Paquete o carpeta | Responsabilidad |
| --- | --- |
| controller | Rutas, solicitudes y datos para las vistas |
| service | Reglas del negocio y transacciones |
| repository | Consultas y acceso a la base mediante JPA |
| domain | Entidades y relaciones |
| config | Autenticación y permisos |
| src/main/resources/templates | Páginas Thymeleaf con Bootstrap |
| src/test | Pruebas con una base H2 aislada de MySQL |

## Instalación y ejecución en Windows

1. Instalar un JDK compatible con Java 21 y MySQL. Verificar el JDK seleccionado
   por NetBeans y por Maven. La compilación del proyecto tiene como destino Java 21.

2. Crear la base en MySQL Workbench.

   ```sql
   CREATE DATABASE IF NOT EXISTS vitralux_erp
       CHARACTER SET utf8mb4
       COLLATE utf8mb4_unicode_ci;
   ```

3. Abrir PowerShell en la carpeta que contiene pom.xml y definir las credenciales locales.

   ```powershell
   $env:VITRALUX_DB_USER = 'root'
   $env:VITRALUX_DB_PASSWORD = [System.Net.NetworkCredential]::new(
       '',
       (Read-Host 'Contraseña de MySQL' -AsSecureString)
   ).Password
   ```

   La URL predeterminada es jdbc:mysql://localhost:3306/vitralux_erp.
   Para otro servidor o puerto, definir VITRALUX_DB_URL.

4. En una base nueva, definir la contraseña del primer administrador.

   ```powershell
   $env:VITRALUX_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new(
       '',
       (Read-Host 'Contraseña inicial del administrador' -AsSecureString)
   ).Password
   ```

   Debe tener al menos ocho caracteres y hasta 72 bytes.
   Esta variable crea la cuenta inicial si todavía no existe un administrador.
   El correo inicial es admin@vitralux.local. Una cuenta existente conserva su contraseña.

5. Ejecutar Maven Wrapper y abrir http://localhost:8080/.

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Hibernate crea y actualiza las tablas mediante ddl-auto=update.
   Las contraseñas de usuarios se almacenan con BCrypt.

## Módulos y permisos

| Rol | Funcionalidades disponibles |
| --- | --- |
| Administrador | Clientes, catálogo, cotizaciones, ventas, abonos, órdenes, usuarios, proveedores, compras e inventario |
| Vendedor | Clientes, catálogo, cotizaciones y ventas. La eliminación de clientes y el registro de abonos están restringidos al administrador |
| Encargado de compras | Proveedores, compras, materiales e historial de movimientos |
| Encargado de producción | Órdenes de trabajo y consulta de ventas |
| Instalador | Consulta de instalaciones asignadas y actualización de su estado |

Las restricciones se aplican en el servidor y el panel muestra los módulos autorizados.
Para probar diferentes perfiles, crear cuentas desde Usuarios con la cuenta administradora.
Al modificar un rol, cerrar la sesión de esa cuenta y volver a ingresar para aplicar el cambio.

## Preparar datos y demostrar compras e inventario

1. Como administrador o encargado de compras, crear un proveedor con nombre,
   teléfono y correo.
2. Crear un material llamado Perfil de aluminio, unidad metros y existencia inicial cero.
3. Registrar una compra para ese proveedor con 10 metros a un costo unitario de 2500.
4. Revisar el detalle. El total debe ser 25000 y el inventario debe mostrar 10 metros.
5. Registrar una salida de 3 metros con un motivo. Deben quedar 7 metros.
6. Intentar una salida de 8 metros. Debe rechazarse y conservar los 7 metros.
7. Revisar el historial de movimientos con fecha, cantidad, motivo y responsable.
8. Ingresar como vendedor e intentar abrir /compras y /inventario.
   Debe recibirse una respuesta 403.

Las existencias iniciales positivas también generan un movimiento.
Se admiten cantidades con hasta tres decimales y costos con hasta dos.
Cada subtotal de compra se redondea a dos decimales con HALF_UP.
El total se calcula en el servidor sumando los subtotales.

La compra, sus detalles, las entradas y las existencias se guardan en una misma transacción.
Si alguna operación falla, se revierte todo el registro.
El bloqueo de materiales evita descontar más stock del disponible cuando hay solicitudes simultáneas.
Cada formulario de compra incluye una clave única para evitar duplicados al reenviarlo.

## Comprobar en MySQL

```sql
USE vitralux_erp;
SHOW TABLES;
SELECT id, nombre, unidad, existencia FROM materiales;
SELECT id, proveedor_id, fecha, total FROM compras ORDER BY id DESC;
SELECT compra_id, material_id, cantidad, costo FROM detalle_compras;
SELECT material_id, tipo, cantidad, fecha, motivo, responsable
FROM movimientos_inventario ORDER BY id DESC;
```

## Pruebas automáticas

```powershell
.\mvnw.cmd test
```

El perfil test usa H2 en memoria con compatibilidad MySQL.
Cubre el cálculo de compras, su reenvío, la reversión de compras fallidas,
las salidas simultáneas, la navegación de los módulos, los permisos por rol
y el envío HTTP del formulario con protección CSRF.
Los resultados se escriben en target/surefire-reports.

La suite actual incluye trece pruebas de integración y de carga del contexto.
La verificación de estos nuevos módulos sobre MySQL y el arranque con JDK 21
quedan pendientes de la demostración local.

## Historias del bloque de compras

| Historia | Implementación |
| --- | --- |
| HU-13 | Registro, consulta y edición de proveedores |
| HU-14 | Compras vinculadas a proveedor y materiales, con detalles y total |
| HU-15 | Historial de compras con fecha y total |
| HU-16 | Catálogo de materiales con unidad y existencia inicial |
| HU-17 | Entradas y salidas que actualizan existencias con trazabilidad |

Los bloques previos implementan HU-01 a HU-12, HU-18 y HU-25.
La finalización de HU-03 requiere demostrar la restricción de eliminación con
registros asociados y los permisos del administrador.

## Órdenes, instalaciones y reportes

- Crear órdenes desde ventas en Órdenes de trabajo.
- Avanzar cada orden de Pendiente a En proceso y después a Finalizada.
- Usar Ver pendientes para consultar las órdenes que requieren trabajo.
- Como administrador, programar una instalación seleccionando una orden,
  una cuenta con rol Instalador y una fecha de hoy o posterior.
- Cada instalador consulta y actualiza únicamente sus propias asignaciones.
  Los estados avanzan de Programada a En proceso y después a Finalizada.
- Como administrador, consultar Reportes por rango de fechas.
  El filtro Solo saldos pendientes muestra las ventas con saldo positivo en ese período.
- Los abonos y el saldo se calculan a partir de los pagos persistidos.
  El campo Estado de la venta representa el estado de pago.

## Español e inglés

El selector ES / EN está en la barra superior y funciona también en el inicio de sesión.
La selección se conserva en la sesión al cambiar de pantalla.
Los archivos messages.properties y messages_en.properties contienen los textos.
Los datos registrados por el usuario conservan su contenido original.

La barra lateral concentra los módulos permitidos para cada rol.
La cabecera compartida incluye Volver al panel en las pantallas internas.
En pantallas pequeñas, la navegación se adapta y puede contraerse.
Los logos oficiales de Vitralux se incluyen en el acceso y en la navegación.
El panel presenta indicadores reales y registros recientes, según el rol de la cuenta.
La paleta azul, blanco y gris y los componentes Bootstrap mantienen la propuesta del prototipo.

## Cotizaciones en PDF e investigación adicional

En el detalle de una cotización, Descargar PDF genera un documento con cliente,
fecha, estado, conceptos, cantidades, precios y total. El documento usa el idioma
activo de la sesión y expresa sus importes en CRC.

Se incorporó OpenPDF 3.0.0 como funcionalidad de investigación adicional.
El servidor construye el PDF con los precios guardados al cotizar.
La generación usa tablas con cabecera repetida y distribución automática entre páginas.
La rama 3.0 de OpenPDF admite Java 21.

Referencias técnicas de la implementación

- [Proyecto y compatibilidad de OpenPDF](https://github.com/LibrePDF/OpenPDF)
- [Internacionalización en Spring MVC](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet/localeresolver.html)

## Cuentas opcionales para la demostración

Para crear una cuenta por cada rol en la base local, activar el perfil demo.
Primero definir VITRALUX_DB_USER y VITRALUX_DB_PASSWORD como se indica arriba.
Después ejecutar lo siguiente en PowerShell.

```powershell
$env:VITRALUX_DEMO_PASSWORD = [System.Net.NetworkCredential]::new(
    '',
    (Read-Host 'Contraseña para las nuevas cuentas demo' -AsSecureString)
).Password
.\\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

| Correo | Rol |
| --- | --- |
| demo.administrador@vitralux.local | Administrador |
| demo.vendedor@vitralux.local | Vendedor |
| demo.compras@vitralux.local | Encargado de compras |
| demo.produccion@vitralux.local | Encargado de producción |
| demo.instalador@vitralux.local | Instalador |

Las cuentas nuevas usan la contraseña definida en VITRALUX_DEMO_PASSWORD.
Las cuentas demo que ya existen conservan su contraseña.
El perfil normal permite crear las cuentas desde Usuarios.
Para una demostración externa, facilitar al docente las credenciales de la base de prueba.

## Recorrido de defensa funcional

1. Ingresar como administrador y mostrar clientes y catálogo.
2. Crear una cotización, descargarla en PDF, aprobarla y generar su venta.
3. Registrar un abono y comprobar el saldo de la venta.
4. Crear una orden desde la venta y actualizar su avance.
5. Programar una instalación, ingresar como instalador y actualizar su asignación.
6. Demostrar proveedores, compras y el cambio de existencias en inventario.
7. Consultar los reportes, filtrar ventas pendientes y contrastar sus montos con MySQL.
8. Cambiar a inglés y navegar por formularios, listados y reportes.
9. Demostrar que cada rol tiene menús y acciones restringidos.

## Estado del backlog

| Historias | Funcionalidad implementada |
| --- | --- |
| HU-01 a HU-03 | Clientes, edición, consulta y eliminación con restricciones de integridad y rol |
| HU-04 y HU-05 | Productos y servicios: registro, edición y eliminación por el administrador con confirmación; se conservan los registros asociados a cotizaciones o ventas |
| HU-06 a HU-08 | Cotizaciones y estados |
| HU-09 y HU-10 | Ventas desde cotizaciones aprobadas |
| HU-11 y HU-12 | Abonos y saldos |
| HU-13 a HU-17 | Proveedores, compras y movimientos de inventario |
| HU-18 a HU-20 | Órdenes, avance y consulta de pendientes |
| HU-21 y HU-22 | Instalaciones con estados seleccionables, observaciones, pendientes, incidencias, garantías y seguimiento con fecha y responsable |
| HU-23 y HU-24 | Reportes de ventas y saldos pendientes por período |
| HU-25 | Usuarios y restricciones por rol |

La suite de pruebas incluye los flujos de compras y concurrencia de inventario,
las transiciones de órdenes, el aislamiento entre instaladores, los reportes,
el cambio persistente de idioma, la descarga PDF y la integridad de clientes y catálogo. La eliminación del catálogo se valida con productos y servicios libres, registros asociados, permisos y protección CSRF.

## Evidencias de entrega pendientes

- Artículo IEEE y presentación de defensa.
- Evidencia del cliente o análisis de mercado.
- Publicación y revisión de los commits mediante el flujo de GitHub.
- Confirmación del arranque con JDK 21 y recorrido de los módulos nuevos con MySQL.

La compilación y las pruebas de este bloque se ejecutaron en NetBeans con JDK 23.0.2,
compilando para Java 21 y utilizando una base H2 aislada.
Los módulos previos de compras e inventario también fueron verificados manualmente
por el desarrollador con MySQL.


## Seguimiento de instalaciones

En Instalaciones, Ver detalles muestra el cliente, contacto, dirección, orden y trabajos incluidos. El administrador y el instalador asignado pueden seleccionar Programada, En proceso, Pendiente, Finalizada o Garantía y registrar notas. Pendiente exige describir el trabajo restante; Garantía exige explicar la atención requerida. Para finalizar deben resolverse y limpiarse los pendientes. Cada guardado conserva una copia de las notas y el estado con fecha y cuenta responsable. Una instalación finalizada puede reabrirse como garantía. Las instalaciones anteriores conservan sus datos; su historial comienza con los nuevos registros.

Hibernate/JPA agrega los campos de seguimiento y la tabla seguimientos_instalacion al iniciar con ddl-auto=update. Se recomienda respaldar la base antes de actualizar una instalación en uso.
