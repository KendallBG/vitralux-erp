# VITRALUX ERP

Aplicación web para gestionar clientes, catálogo, cotizaciones, ventas, pagos,
órdenes de trabajo, proveedores, compras y materiales de una empresa de vidrio y aluminio.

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
| Instalador | Acceso al panel. El módulo de instalaciones sigue pendiente |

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

La última ejecución en NetBeans usó JDK 23.0.2 y terminó con seis pruebas aprobadas.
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

## Trabajo pendiente para la entrega final

- Actualización y consulta de avance de órdenes, instalaciones y reportes.
- Internacionalización funcional.
- Funcionalidad investigada y su documentación.
- Validación final del backlog y de los permisos en las vistas anteriores.
- Evidencia del cliente o análisis de mercado.
- Artículo IEEE y presentación de defensa.
- Revisión y publicación de las ramas y pull requests que correspondan al trabajo realizado.

