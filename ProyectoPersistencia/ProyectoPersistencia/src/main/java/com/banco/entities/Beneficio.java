package com.banco.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinTable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/** Beneficios que pueden compartirse entre varios clientes del banco. */
@Entity
@Table(name = "tb_beneficio")
public class Beneficio {

    @jakarta.persistence.Version
    @Column(name = "version_registro", nullable = false, columnDefinition = "bigint default 0")
    private long versionRegistro;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 60, unique = true)
    private String nombre;

    @Column(name = "descripcion", length = 200)
    private String descripcion;

    // Lado propietario: la tabla intermedia registra cliente_id y beneficio_id.
    @ManyToMany
    @JoinTable(
        name = "tb_cliente_beneficio",
        joinColumns = @JoinColumn(name = "beneficio_id"),
        inverseJoinColumns = @JoinColumn(name = "cliente_id")
    )
    private List<Cliente> clientes = new ArrayList<>();

    public Beneficio() {
    }

    public Beneficio(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public List<Cliente> getClientes() { return clientes; }

    public void agregarCliente(Cliente cliente) {
        if (cliente != null && !clientes.contains(cliente)) {
            clientes.add(cliente);
            cliente.getBeneficios().add(this);
        }
    }

    @Override
    public String toString() {
        return "ID " + id + " | " + nombre + " | " + descripcion;
    }
}
