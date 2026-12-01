package com.mycompany.proyectopersistencia;

import com.banco.entities.Cliente;
import com.banco.entities.Beneficio;
import com.banco.entities.CuentaBancaria;
import com.banco.entities.Plan;
import com.banco.entities.Prestamo;
import com.banco.entities.TarjetaCredito;
import com.banco.entities.TarjetaDebito;
import com.banco.entities.TipoTarjetaDebito;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import javax.swing.SwingUtilities;
import java.util.function.Consumer;

public class ProyectoPersistencia {

    private static final Random AZAR = new Random();
    private static final String REGEX_CORREO = "^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$";
    private final EntityManager manager;
    private final VentanaBanco vista;

    private ProyectoPersistencia(EntityManager manager, VentanaBanco vista) {
        this.manager = manager;
        this.vista = vista;
    }

    /** Catalogo fijo de planes: nombre, datos en GB, minutos incluidos, costo mensual. */
    private static final Object[][] CATALOGO_PLANES = {
        {"Plan Basico", 2, 100, new BigDecimal("9.99")},
        {"Plan Plus", 5, 250, new BigDecimal("15.99")},
        {"Plan Premium", 10, 500, new BigDecimal("24.99")},
        {"Plan Ilimitado", 20, 1000, new BigDecimal("34.99")},
    };

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ProyectoPersistencia::abrir);
    }

    private static void abrir() {
        VentanaBanco vista = new VentanaBanco();
        vista.accion("Clientes", "Crear cliente y cuenta", ProyectoPersistencia::crearClienteYCuenta);
        vista.accion("Clientes", "Listar", ProyectoPersistencia::listarClientes);
        vista.accion("Clientes", "Actualizar celular/correo", ProyectoPersistencia::actualizarCliente);
        vista.accion("Clientes", "Eliminar", ProyectoPersistencia::eliminarCliente);
        vista.accion("Tarjetas de crédito", "Crear", ProyectoPersistencia::crearTarjetaCredito);
        vista.accion("Tarjetas de crédito", "Listar", ProyectoPersistencia::listarTarjetasCredito);
        vista.accion("Tarjetas de crédito", "Actualizar cupo y estado", ProyectoPersistencia::actualizarTarjetaCredito);
        vista.accion("Tarjetas de crédito", "Eliminar", ProyectoPersistencia::eliminarTarjetaCredito);
        vista.accion("Tarjetas de crédito", "Listar tarjetas de un cliente", ProyectoPersistencia::listarTarjetasCreditoPorCliente);
        vista.accion("Tarjetas de débito", "Crear", ProyectoPersistencia::crearTarjetaDebito);
        vista.accion("Tarjetas de débito", "Listar", ProyectoPersistencia::listarTarjetasDebito);
        vista.accion("Tarjetas de débito", "Actualizar saldo y estado", ProyectoPersistencia::actualizarTarjetaDebito);
        vista.accion("Tarjetas de débito", "Eliminar", ProyectoPersistencia::eliminarTarjetaDebito);
        vista.accion("Préstamos", "Crear", ProyectoPersistencia::crearPrestamo);
        vista.accion("Préstamos", "Listar", ProyectoPersistencia::listarPrestamos);
        vista.accion("Préstamos", "Actualizar estado", ProyectoPersistencia::actualizarPrestamo);
        vista.accion("Préstamos", "Eliminar", ProyectoPersistencia::eliminarPrestamo);
        vista.accion("Planes", "Asignar un plan del catálogo", ProyectoPersistencia::crearPlan);
        vista.accion("Planes", "Listar", ProyectoPersistencia::listarPlanes);
        vista.accion("Planes", "Actualizar estado", ProyectoPersistencia::actualizarPlan);
        vista.accion("Planes", "Eliminar", ProyectoPersistencia::eliminarPlan);
        vista.accion("Beneficios", "Crear beneficio", ProyectoPersistencia::crearBeneficio);
        vista.accion("Beneficios", "Listar beneficios", ProyectoPersistencia::listarBeneficios);
        vista.accion("Beneficios", "Asignar beneficio a un cliente", ProyectoPersistencia::asignarBeneficio);
        vista.accion("Consultas JPQL", "Buscar clientes por apellido", ProyectoPersistencia::consultaClientesPorApellido);
        vista.accion("Consultas JPQL", "Préstamos activos desde un monto", ProyectoPersistencia::consultaPrestamosActivos);
        vista.accion("Consultas JPQL", "Planes activos hasta un costo mensual", ProyectoPersistencia::consultaPlanesActivos);
        vista.setVisible(true);
    }

    static EntityManagerFactory conectar() {
        return Persistence.createEntityManagerFactory("com.mycompany_ProyectoPersistencia_jar_1.0-SNAPSHOTPU");
    }

    static void ejecutar(EntityManagerFactory fabrica, VentanaBanco vista, Consumer<ProyectoPersistencia> accion) {
        try (EntityManager manager = fabrica.createEntityManager()) {
            accion.accept(new ProyectoPersistencia(manager, vista));
        }
    }

    void cargarEjemplos() {
        List<String> creados = prepararEjemplos();
        if (creados.isEmpty()) {
            vista.mostrar("Las cédulas de ejemplo ya están registradas. No se agregó ningún cliente.");
        } else {
            vista.mostrar("Datos de ejemplo cargados para " + String.join(", ", creados) + ".");
        }
    }

    private List<String> prepararEjemplos() {
        List<String> creados = new java.util.ArrayList<>();
        enTransaccion(() -> {
            manager.createNativeQuery("select 1 from pg_advisory_xact_lock(743158202)")
                    .getSingleResult();
            agregarEjemplo("Ana", "Vega", "0000000001", "450.00", 0, creados);
            agregarEjemplo("Luis", "Mora", "0000000002", "1200.00", 1, creados);
            agregarEjemplo("Sofía", "Luna", "0000000003", "850.00", 2, creados);
        });
        return creados;
    }

    private void agregarEjemplo(String nombre, String apellido, String cedula, String saldo,
                                int indicePlan, List<String> creados) {
        long existentes = manager.createQuery("select count(c) from Cliente c where c.cedula = :cedula", Long.class)
                .setParameter("cedula", cedula).getSingleResult();
        if (existentes > 0) return;

        String sufijo = cedula.substring(6);
        String numeroCuenta = "DEMO-" + cedula;
        BigDecimal disponible = new BigDecimal(saldo);
        Cliente cliente = new Cliente(nombre, apellido, cedula, "090000" + sufijo,
                "demo" + sufijo + "@example.com");
        cliente.setCuenta(new CuentaBancaria(cliente, numeroCuenta, disponible));
        manager.persist(cliente);
        LocalDate vencimiento = LocalDate.now().plusYears(3);
        manager.persist(new TarjetaCredito(cliente, sufijo, vencimiento, disponible, "ACTIVA"));
        manager.persist(new TarjetaDebito(cliente, sufijo, vencimiento, numeroCuenta, disponible,
                TipoTarjetaDebito.FISICA, "ACTIVA"));
        manager.persist(new Prestamo(cliente, disponible, 12, new BigDecimal("9.50"), "ACTIVO"));
        Object[] plan = CATALOGO_PLANES[indicePlan];
        manager.persist(new Plan(cliente, (String) plan[0], (Integer) plan[1], (Integer) plan[2],
                (BigDecimal) plan[3], "ACTIVO"));
        String nombreBeneficio = "Descuento de ejemplo " + sufijo;
        Beneficio beneficio = manager.createQuery("select b from Beneficio b where b.nombre = :nombre", Beneficio.class)
                .setParameter("nombre", nombreBeneficio).getResultList().stream().findFirst().orElseGet(() -> {
                    Beneficio nuevo = new Beneficio(nombreBeneficio, "Descuento en comercios de ejemplo");
                    manager.persist(nuevo);
                    return nuevo;
                });
        beneficio.agregarCliente(cliente);
        creados.add(cliente.getNombreCompleto());
    }

    private void enTransaccion(Runnable accion) {
        manager.getTransaction().begin();
        try {
            accion.run();
            manager.getTransaction().commit();
        } catch (RuntimeException e) {
            if (manager.getTransaction().isActive()) {
                manager.getTransaction().rollback();
            }
            throw e;
        }
    }

    /** Lista los clientes y devuelve el que el usuario elija por ID, o null si cancela o no hay ninguno. */
    private Cliente seleccionarCliente() {
        List<Cliente> clientes = manager
                .createQuery("select c from Cliente c left join fetch c.cuenta order by c.id", Cliente.class)
                .getResultList();
        if (clientes.isEmpty()) {
            vista.mostrar("No hay clientes registrados. Cree uno primero en el menú Clientes.");
            return null;
        }
        return vista.elegir("Seleccione un cliente", clientes);
    }

    // Clientes y cuentas

    private void crearClienteYCuenta() {
        String[] campos = vista.formulario("Nombre", "Apellido", "Cédula de 10 dígitos", "Celular de 10 dígitos", "Correo", "Saldo inicial");
        String nombre = campos[0];
        if (nombre.isEmpty()) {
            vista.mostrar("El nombre es obligatorio.");
            return;
        }
        String apellido = campos[1];
        if (apellido.isEmpty()) {
            vista.mostrar("El apellido es obligatorio.");
            return;
        }
        if (nombre.toLowerCase().endsWith(" " + apellido.toLowerCase())) {
            nombre = nombre.substring(0, nombre.length() - apellido.length()).trim();
        }
        String cedula = campos[2];
        if (!cedula.matches("\\d{10}")) {
            vista.mostrar("La cedula debe tener exactamente 10 dígitos.");
            return;
        }
        String celular = campos[3];
        if (!celular.matches("\\d{10}")) {
            vista.mostrar("El celular debe tener exactamente 10 dígitos.");
            return;
        }
        String correo = campos[4];
        if (!correo.matches(REGEX_CORREO)) {
            vista.mostrar("Correo no válido. Use un correo con formato válido, por ejemplo nombre@gmail.com o nombre@yahoo.com.");
            return;
        }
        BigDecimal saldoInicial;
        try {
            saldoInicial = new BigDecimal(campos[5]);
        } catch (NumberFormatException ex) {
            vista.mostrar("El saldo inicial no es un número válido.");
            return;
        }
        if (saldoInicial.signum() < 0) {
            vista.mostrar("El saldo inicial no puede ser negativo.");
            return;
        }
        Cliente cliente = new Cliente(nombre, apellido, cedula, celular, correo);
        String numeroCuenta = "PICH" + String.format("%08d", AZAR.nextInt(100_000_000));
        CuentaBancaria cuenta = new CuentaBancaria(cliente, numeroCuenta, saldoInicial);
        cliente.setCuenta(cuenta);
        // persist() en el cliente basta: el cascade = ALL de Cliente guarda tambien la cuenta.
        enTransaccion(() -> manager.persist(cliente));
        vista.mostrar("Cliente creado con ID " + cliente.getId() + " y cuenta " + numeroCuenta);
    }

    private void listarClientes() {
        List<Cliente> clientes = manager
                .createQuery("select c from Cliente c left join fetch c.cuenta order by c.id", Cliente.class)
                .getResultList();
        if (clientes.isEmpty()) {
            vista.mostrar("No hay clientes registrados.");
            return;
        }
        for (Cliente c : clientes) {
            String cuentaTxt = c.getCuenta() == null ? "sin cuenta"
                    : c.getCuenta().getNumeroCuenta() + " / $" + c.getCuenta().getSaldo();
            vista.mostrar("ID " + c.getId() + " | " + c.getNombreCompleto() + " | CI " + c.getCedula()
                    + " | " + c.getCelularEnmascarado() + " | " + c.getCorreo() + " | " + cuentaTxt);
        }
    }

    private void actualizarCliente() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        String[] campos = vista.formulario("Nuevo celular de 10 dígitos", "Nuevo correo");
        String celular = campos[0];
        if (!celular.matches("\\d{10}")) {
            vista.mostrar("El celular debe tener exactamente 10 dígitos.");
            return;
        }
        String correo = campos[1];
        if (!correo.matches(REGEX_CORREO)) {
            vista.mostrar("Correo no válido. Use un correo con formato válido, por ejemplo nombre@gmail.com o nombre@yahoo.com.");
            return;
        }
        enTransaccion(() -> {
            cliente.setCelular(celular);
            cliente.setCorreo(correo);
        });
        vista.mostrar("Cliente actualizado.");
    }

    private void eliminarCliente() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        if (!vista.confirmar("¿Eliminar a " + cliente.getNombreCompleto() + " junto con su cuenta, tarjetas, préstamos y planes?")) {
            vista.mostrar("Operación cancelada.");
            return;
        }
        enTransaccion(() -> {
            for (Beneficio beneficio : List.copyOf(cliente.getBeneficios())) {
                beneficio.getClientes().remove(cliente);
            }
            manager.remove(cliente);
        });
        vista.mostrar("Cliente eliminado.");
    }

    // Tarjetas de credito

    private void crearTarjetaCredito() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        String[] campos = vista.formulario("Últimos 4 dígitos", "Vencimiento AAAA-MM-DD", "Cupo");
        String ultimos = campos[0];
        if (!ultimos.matches("\\d{4}")) {
            vista.mostrar("Deben ser exactamente 4 dígitos.");
            return;
        }
        LocalDate vencimiento = LocalDate.parse(campos[1]);
        BigDecimal cupo = new BigDecimal(campos[2]);
        if (cupo.signum() < 0) {
            vista.mostrar("El cupo no puede ser negativo.");
            return;
        }
        TarjetaCredito tarjeta = new TarjetaCredito(cliente, ultimos, vencimiento, cupo, "ACTIVA");
        enTransaccion(() -> manager.persist(tarjeta));
        vista.mostrar("Tarjeta de crédito creada con ID " + tarjeta.getId());
    }

    private void listarTarjetasCredito() {
        List<TarjetaCredito> tarjetas = manager
                .createQuery("select t from TarjetaCredito t order by t.id", TarjetaCredito.class)
                .getResultList();
        if (tarjetas.isEmpty()) {
            vista.mostrar("No hay tarjetas de crédito registradas.");
            return;
        }
        tarjetas.forEach(vista::mostrar);
    }

    private void listarTarjetasCreditoPorCliente() {
        String email = leer("Email del cliente: ");
        List<TarjetaCredito> tarjetas = manager
                .createQuery("select t from TarjetaCredito t where t.cliente.correo = :email order by t.id",
                        TarjetaCredito.class)
                .setParameter("email", email)
                .getResultList();
        if (tarjetas.isEmpty()) {
            vista.mostrar("Ese cliente no tiene tarjetas de crédito.");
            return;
        }
        tarjetas.forEach(vista::mostrar);
    }

    private void actualizarTarjetaCredito() {
        Integer id = Integer.valueOf(leer("ID de la tarjeta: "));
        TarjetaCredito tarjeta = manager.find(TarjetaCredito.class, id);
        if (tarjeta == null) {
            vista.mostrar("No existe una tarjeta de crédito con ese ID.");
            return;
        }
        vista.mostrar("Actual: " + tarjeta);
        BigDecimal cupo = new BigDecimal(leer("Nuevo cupo: "));
        if (cupo.signum() < 0) {
            vista.mostrar("El cupo no puede ser negativo.");
            return;
        }
        String estado = leerEstadoTarjeta();
        if (estado == null) {
            return;
        }
        enTransaccion(() -> {
            tarjeta.setCupo(cupo);
            tarjeta.setEstado(estado);
        });
        vista.mostrar("Tarjeta de crédito actualizada.");
    }

    private void eliminarTarjetaCredito() {
        Integer id = Integer.valueOf(leer("ID de la tarjeta: "));
        TarjetaCredito tarjeta = manager.find(TarjetaCredito.class, id);
        if (tarjeta == null) {
            vista.mostrar("No existe una tarjeta de crédito con ese ID.");
            return;
        }
        if (!vista.confirmar("¿Eliminar este registro?")) return;
        enTransaccion(() -> manager.remove(tarjeta));
        vista.mostrar("Tarjeta de crédito eliminada.");
    }

    // Tarjetas de debito

    private void crearTarjetaDebito() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        String[] campos = vista.formulario("Últimos 4 dígitos", "Vencimiento AAAA-MM-DD", "Número de cuenta asociada", "Saldo disponible");
        String ultimos = campos[0];
        if (!ultimos.matches("\\d{4}")) {
            vista.mostrar("Deben ser exactamente 4 dígitos.");
            return;
        }
        LocalDate vencimiento = LocalDate.parse(campos[1]);
        String cuenta = campos[2];
        if (cuenta.isEmpty()) {
            vista.mostrar("El número de cuenta es obligatorio.");
            return;
        }
        BigDecimal saldo = new BigDecimal(campos[3]);
        if (saldo.signum() < 0) {
            vista.mostrar("El saldo no puede ser negativo.");
            return;
        }
        String tipoTexto = vista.elegir("Tipo de tarjeta", List.of("FISICA", "VIRTUAL"));
        TipoTarjetaDebito tipo;
        try {
            tipo = TipoTarjetaDebito.valueOf(tipoTexto);
        } catch (IllegalArgumentException ex) {
            vista.mostrar("Tipo no válido.");
            return;
        }
        TarjetaDebito tarjeta = new TarjetaDebito(cliente, ultimos, vencimiento, cuenta, saldo, tipo, "ACTIVA");
        enTransaccion(() -> manager.persist(tarjeta));
        vista.mostrar("Tarjeta de débito creada con ID " + tarjeta.getId());
    }

    private void listarTarjetasDebito() {
        List<TarjetaDebito> tarjetas = manager
                .createQuery("select t from TarjetaDebito t order by t.id", TarjetaDebito.class)
                .getResultList();
        if (tarjetas.isEmpty()) {
            vista.mostrar("No hay tarjetas de débito registradas.");
            return;
        }
        tarjetas.forEach(vista::mostrar);
    }

    private void actualizarTarjetaDebito() {
        Integer id = Integer.valueOf(leer("ID de la tarjeta: "));
        TarjetaDebito tarjeta = manager.find(TarjetaDebito.class, id);
        if (tarjeta == null) {
            vista.mostrar("No existe una tarjeta de débito con ese ID.");
            return;
        }
        vista.mostrar("Actual: " + tarjeta);
        BigDecimal saldo = new BigDecimal(leer("Nuevo saldo: "));
        if (saldo.signum() < 0) {
            vista.mostrar("El saldo no puede ser negativo.");
            return;
        }
        String estado = leerEstadoTarjeta();
        if (estado == null) {
            return;
        }
        enTransaccion(() -> {
            tarjeta.setSaldoDisponible(saldo);
            tarjeta.setEstado(estado);
        });
        vista.mostrar("Tarjeta de débito actualizada.");
    }

    private void eliminarTarjetaDebito() {
        Integer id = Integer.valueOf(leer("ID de la tarjeta: "));
        TarjetaDebito tarjeta = manager.find(TarjetaDebito.class, id);
        if (tarjeta == null) {
            vista.mostrar("No existe una tarjeta de débito con ese ID.");
            return;
        }
        if (!vista.confirmar("¿Eliminar este registro?")) return;
        enTransaccion(() -> manager.remove(tarjeta));
        vista.mostrar("Tarjeta de débito eliminada.");
    }

    private String leerEstadoTarjeta() {
        String estado = vista.elegir("Nuevo estado", List.of("ACTIVA", "BLOQUEADA", "CANCELADA"));
        if (!estado.matches("ACTIVA|BLOQUEADA|CANCELADA")) {
            vista.mostrar("Estado no válido.");
            return null;
        }
        return estado;
    }

    // Prestamos

    private void crearPrestamo() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        String[] campos = vista.formulario("Monto del préstamo", "Plazo en meses", "Tasa de interés anual en porcentaje");
        BigDecimal monto = new BigDecimal(campos[0]);
        if (monto.signum() <= 0) {
            vista.mostrar("El monto debe ser mayor que cero.");
            return;
        }
        Integer plazo = Integer.valueOf(campos[1]);
        if (plazo <= 0) {
            vista.mostrar("El plazo debe ser mayor que cero.");
            return;
        }
        BigDecimal tasa = new BigDecimal(campos[2]);
        if (tasa.signum() < 0) {
            vista.mostrar("La tasa no puede ser negativa.");
            return;
        }
        Prestamo prestamo = new Prestamo(cliente, monto, plazo, tasa, "ACTIVO");
        enTransaccion(() -> manager.persist(prestamo));
        vista.mostrar("Préstamo creado con ID " + prestamo.getId());
    }

    private void listarPrestamos() {
        List<Prestamo> prestamos = manager
                .createQuery("select p from Prestamo p order by p.id", Prestamo.class)
                .getResultList();
        if (prestamos.isEmpty()) {
            vista.mostrar("No hay préstamos registrados.");
            return;
        }
        prestamos.forEach(vista::mostrar);
    }

    private void actualizarPrestamo() {
        Integer id = Integer.valueOf(leer("ID del préstamo: "));
        Prestamo prestamo = manager.find(Prestamo.class, id);
        if (prestamo == null) {
            vista.mostrar("No existe un préstamo con ese ID.");
            return;
        }
        vista.mostrar("Actual: " + prestamo);
        String estado = vista.elegir("Nuevo estado", List.of("ACTIVO", "PAGADO", "VENCIDO"));
        if (!estado.matches("ACTIVO|PAGADO|VENCIDO")) {
            vista.mostrar("Estado no válido.");
            return;
        }
        enTransaccion(() -> prestamo.setEstado(estado));
        vista.mostrar("Préstamo actualizado.");
    }

    private void eliminarPrestamo() {
        Integer id = Integer.valueOf(leer("ID del préstamo: "));
        Prestamo prestamo = manager.find(Prestamo.class, id);
        if (prestamo == null) {
            vista.mostrar("No existe un préstamo con ese ID.");
            return;
        }
        if (!vista.confirmar("¿Eliminar este registro?")) return;
        enTransaccion(() -> manager.remove(prestamo));
        vista.mostrar("Préstamo eliminado.");
    }

    // Planes

    private void crearPlan() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) {
            return;
        }
        List<String> opciones = java.util.Arrays.stream(CATALOGO_PLANES)
                .map(p -> p[0] + " · " + p[1] + " GB · " + p[2] + " minutos · $" + p[3] + "/mes")
                .toList();
        int indice = opciones.indexOf(vista.elegir("Seleccione un plan", opciones));
        Object[] elegido = CATALOGO_PLANES[indice];
        Plan plan = new Plan(cliente, (String) elegido[0], (Integer) elegido[1], (Integer) elegido[2],
                (BigDecimal) elegido[3], "ACTIVO");
        enTransaccion(() -> manager.persist(plan));
        vista.mostrar("Plan asignado con ID " + plan.getId());
    }

    private void listarPlanes() {
        List<Plan> planes = manager
                .createQuery("select p from Plan p order by p.id", Plan.class)
                .getResultList();
        if (planes.isEmpty()) {
            vista.mostrar("No hay planes registrados.");
            return;
        }
        planes.forEach(vista::mostrar);
    }

    private void actualizarPlan() {
        Integer id = Integer.valueOf(leer("ID del plan: "));
        Plan plan = manager.find(Plan.class, id);
        if (plan == null) {
            vista.mostrar("No existe un plan con ese ID.");
            return;
        }
        vista.mostrar("Actual: " + plan);
        String estado = vista.elegir("Nuevo estado", List.of("ACTIVO", "CANCELADO"));
        if (!estado.matches("ACTIVO|CANCELADO")) {
            vista.mostrar("Estado no válido.");
            return;
        }
        enTransaccion(() -> plan.setEstado(estado));
        vista.mostrar("Plan actualizado.");
    }

    private void eliminarPlan() {
        Integer id = Integer.valueOf(leer("ID del plan: "));
        Plan plan = manager.find(Plan.class, id);
        if (plan == null) {
            vista.mostrar("No existe un plan con ese ID.");
            return;
        }
        if (!vista.confirmar("¿Eliminar este registro?")) return;
        enTransaccion(() -> manager.remove(plan));
        vista.mostrar("Plan eliminado.");
    }

    // Beneficios: ejemplo funcional de la relacion muchos a muchos

    private void crearBeneficio() {
        String[] campos = vista.formulario("Nombre del beneficio", "Descripción");
        String nombre = campos[0];
        if (nombre.isBlank()) {
            vista.mostrar("El nombre es obligatorio.");
            return;
        }
        String descripcion = campos[1];
        Beneficio beneficio = new Beneficio(nombre, descripcion);
        enTransaccion(() -> manager.persist(beneficio));
        vista.mostrar("Beneficio creado con ID " + beneficio.getId());
    }

    private void listarBeneficios() {
        List<Beneficio> beneficios = manager.createQuery(
                "select distinct b from Beneficio b left join fetch b.clientes order by b.nombre",
                Beneficio.class).getResultList();
        if (beneficios.isEmpty()) {
            vista.mostrar("No hay beneficios registrados.");
            return;
        }
        for (Beneficio b : beneficios) {
            vista.mostrar(b + " | clientes asociados: " + b.getClientes().size());
        }
    }

    private void asignarBeneficio() {
        Cliente cliente = seleccionarCliente();
        if (cliente == null) return;
        List<Beneficio> beneficios = manager.createQuery(
                "select b from Beneficio b order by b.id", Beneficio.class).getResultList();
        if (beneficios.isEmpty()) {
            vista.mostrar("Primero debe crear un beneficio.");
            return;
        }
        Beneficio beneficio = vista.elegir("Seleccione un beneficio", beneficios);
        if (beneficio.getClientes().stream().anyMatch(c -> c.getId().equals(cliente.getId()))) {
            vista.mostrar("Ese beneficio ya está asignado al cliente.");
            return;
        }
        enTransaccion(() -> beneficio.agregarCliente(cliente));
        vista.mostrar("Beneficio asignado correctamente.");
    }

    // Consultas JPQL requeridas por la actividad: filtros, orden y paginacion

    private int[] leerPaginacion() {
        String[] campos = vista.formulario("Número de página desde 1", "Registros por página");
        int pagina = Integer.parseInt(campos[0]);
        int tamano = Integer.parseInt(campos[1]);
        if (pagina < 1 || tamano < 1 || tamano > 100) {
            throw new IllegalArgumentException("La página debe ser >= 1 y el tamano entre 1 y 100.");
        }
        return new int[]{pagina, tamano};
    }

    private void consultaClientesPorApellido() {
        String apellido = leer("Apellido o parte del apellido: ");
        int[] pag = leerPaginacion();
        List<Cliente> resultados = manager.createQuery(
                "select c from Cliente c where lower(c.apellido) like lower(:apellido) order by c.nombre asc, c.apellido asc, c.id asc",
                Cliente.class)
                .setParameter("apellido", "%" + apellido + "%")
                .setFirstResult(Math.multiplyExact(pag[0] - 1, pag[1]))
                .setMaxResults(pag[1])
                .getResultList();
        vista.mostrar("Resultados de clientes: " + resultados.size());
        resultados.forEach(vista::mostrar);
    }

    private void consultaPrestamosActivos() {
        BigDecimal minimo = new BigDecimal(leer("Monto mínimo del préstamo: "));
        int[] pag = leerPaginacion();
        List<Prestamo> resultados = manager.createQuery(
                "select p from Prestamo p where p.estado = :estado and p.monto >= :minimo order by p.monto desc, p.id asc",
                Prestamo.class)
                .setParameter("estado", "ACTIVO")
                .setParameter("minimo", minimo)
                .setFirstResult(Math.multiplyExact(pag[0] - 1, pag[1]))
                .setMaxResults(pag[1])
                .getResultList();
        vista.mostrar("Préstamos activos encontrados: " + resultados.size());
        resultados.forEach(vista::mostrar);
    }

    private void consultaPlanesActivos() {
        BigDecimal maximo = new BigDecimal(leer("Costo mensual máximo: "));
        int[] pag = leerPaginacion();
        List<Plan> resultados = manager.createQuery(
                "select p from Plan p where p.estado = :estado and p.costoMensual <= :maximo order by p.costoMensual asc, p.id asc",
                Plan.class)
                .setParameter("estado", "ACTIVO")
                .setParameter("maximo", maximo)
                .setFirstResult(Math.multiplyExact(pag[0] - 1, pag[1]))
                .setMaxResults(pag[1])
                .getResultList();
        vista.mostrar("Planes activos encontrados: " + resultados.size());
        resultados.forEach(vista::mostrar);
    }

    private String leer(String mensaje) {
        return vista.pedir(mensaje);
    }
}