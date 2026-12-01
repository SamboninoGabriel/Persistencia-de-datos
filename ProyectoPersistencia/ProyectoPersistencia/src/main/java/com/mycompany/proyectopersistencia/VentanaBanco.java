package com.mycompany.proyectopersistencia;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.awt.*;
import java.awt.event.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

final class VentanaBanco extends JFrame {
    private static final Color AZUL = new Color(0x1565C0);
    private final JTabbedPane pestanas = new JTabbedPane();
    private final Map<String, JPanel> acciones = new LinkedHashMap<>();
    private final JButton ejemplos = new JButton("Cargar datos de ejemplo");
    private final JLabel estado = new JLabel("Listo");
    private final ExecutorService tareas = Executors.newSingleThreadExecutor();
    private final DefaultTableModel datos = new DefaultTableModel(new String[]{"Resultados"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(datos);
    private EntityManagerFactory fabrica;
    private boolean ocupado;
    private String tituloAccion;

    VentanaBanco() {
        super("ProyectoPersistencia · Sistema financiero");
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(new Color(0xE8F0FE));
        cabecera.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel titulo = new JLabel("Sistema financiero");
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        titulo.setForeground(AZUL);
        cabecera.add(titulo, BorderLayout.WEST);
        ejemplos.addActionListener(e -> iniciar(ejemplos.getText(), ProyectoPersistencia::cargarEjemplos));
        cabecera.add(ejemplos, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setBorder(new EmptyBorder(8, 12, 8, 12));
        centro.add(pestanas, BorderLayout.NORTH);
        tabla.setRowHeight(25);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setForeground(AZUL);
        JScrollPane resultados = new JScrollPane(tabla);
        resultados.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                tabla.getColumnModel().getColumn(0).setPreferredWidth(Math.max(
                        tabla.getColumnModel().getColumn(0).getPreferredWidth(),
                        resultados.getViewport().getWidth()));
            }
        });
        centro.add(resultados, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setBorder(new EmptyBorder(4, 14, 8, 14));
        add(estado, BorderLayout.SOUTH);
        pestanas.addChangeListener(e -> datos.setRowCount(0));
        setSize(1000, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (ocupado) return;
                dispose();
                tareas.execute(() -> { if (fabrica != null) fabrica.close(); });
                tareas.shutdown();
            }
        });
    }

    void accion(String grupo, String nombre, Consumer<ProyectoPersistencia> operacion) {
        JPanel panel = acciones.computeIfAbsent(grupo, clave -> {
            JPanel nuevo = new JPanel(new FlowLayout(FlowLayout.LEFT));
            pestanas.addTab(clave, nuevo);
            return nuevo;
        });
        JButton boton = new JButton(nombre);
        if (nombre.startsWith("Crear")) boton.setIcon(Iconos.guardar(AZUL));
        if (nombre.equals("Eliminar")) boton.setIcon(Iconos.eliminar(new Color(0xC62828)));
        boton.addActionListener(e -> iniciar(grupo + " · " + nombre, operacion));
        panel.add(boton);
    }

    private void iniciar(String titulo, Consumer<ProyectoPersistencia> operacion) {
        if (ocupado) return;
        tituloAccion = titulo;
        datos.setRowCount(0);
        bloquear(true);
        tareas.execute(() -> {
            try {
                if (fabrica == null) fabrica = ProyectoPersistencia.conectar();
                ProyectoPersistencia.ejecutar(fabrica, this, operacion);
            } catch (CancellationException e) {
                mostrar("Operación cancelada.");
            } catch (NumberFormatException | ArithmeticException e) {
                mostrar("Revise el valor numérico ingresado.");
            } catch (java.time.format.DateTimeParseException e) {
                mostrar("Ingrese una fecha válida en formato AAAA-MM-DD.");
            } catch (RuntimeException e) {
                String mensaje = e.getMessage();
                for (Throwable causa = e; causa != null; causa = causa.getCause()) {
                    if (causa instanceof OptimisticLockException) {
                        mensaje = "Otro usuario modificó el registro. Consulte los datos y vuelva a intentarlo.";
                        break;
                    }
                }
                mostrar("No se completó la operación. " + mensaje);
            } finally {
                SwingUtilities.invokeLater(() -> bloquear(false));
            }
        });
    }

    private void bloquear(boolean valor) {
        ocupado = valor;
        ejemplos.setEnabled(!valor);
        pestanas.setEnabled(!valor);
        for (JPanel panel : acciones.values())
            for (Component c : panel.getComponents()) c.setEnabled(!valor);
        estado.setText(valor ? tituloAccion + "…" : "Listo");
    }

    void mostrar(Object valor) {
        String mensaje = String.valueOf(valor);
        SwingUtilities.invokeLater(() -> {
            datos.addRow(new Object[]{mensaje});
            var columna = tabla.getColumnModel().getColumn(0);
            int ancho = tabla.getFontMetrics(tabla.getFont()).stringWidth(mensaje) + 24;
            columna.setPreferredWidth(Math.max(columna.getPreferredWidth(), ancho));
        });
    }

    private <T> T dialogo(Callable<T> contenido) {
        FutureTask<T> tarea = new FutureTask<>(contenido);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException causa) throw causa;
            throw new IllegalStateException(e.getCause());
        }
    }

    String pedir(String etiqueta) {
        return formulario(etiqueta.strip())[0];
    }

    String[] formulario(String... etiquetas) {
        return dialogo(() -> {
            JPanel campos = new JPanel(new GridLayout(0, 2, 12, 8));
            JTextField[] entradas = new JTextField[etiquetas.length];
            for (int i = 0; i < etiquetas.length; i++) {
                entradas[i] = new JTextField(24);
                JLabel etiqueta = new JLabel(etiquetas[i]);
                etiqueta.setLabelFor(entradas[i]);
                campos.add(etiqueta);
                campos.add(entradas[i]);
            }
            int opcion = JOptionPane.showConfirmDialog(this, campos, tituloAccion,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) throw new CancellationException();
            return java.util.Arrays.stream(entradas).map(c -> c.getText().strip()).toArray(String[]::new);
        });
    }

    <T> T elegir(String titulo, List<T> opciones) {
        return dialogo(() -> {
            JComboBox<T> lista = new JComboBox<>();
            opciones.forEach(lista::addItem);
            int opcion = JOptionPane.showConfirmDialog(this, lista, titulo,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) throw new CancellationException();
            return opciones.get(lista.getSelectedIndex());
        });
    }

    boolean confirmar(String mensaje) {
        return dialogo(() -> JOptionPane.showConfirmDialog(this, mensaje, tituloAccion,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION);
    }
}
