package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Cultivo implements Serializable {
    private static final long serialVersionUID = 1L;

    private UUID id;
    private String especie;
    private Familia familia;
    private String bancal;
    private LocalDate fechaSiembra;
    private int diasHastaCosecha;
    private int riegoCadaDias;
    private boolean cosechado;
    private List<Tarea> tareas;

    public Cultivo(String especie, Familia familia, String bancal, LocalDate fechaSiembra,
                   int diasHastaCosecha, int riegoCadaDias) {
        this.id = UUID.randomUUID();
        this.especie = especie;
        this.familia = familia;
        this.bancal = normalizarBancal(bancal);
        this.fechaSiembra = fechaSiembra;
        this.diasHastaCosecha = diasHastaCosecha;
        this.riegoCadaDias = riegoCadaDias;
        this.cosechado = false;
        this.tareas = new ArrayList<>();
    }

    public LocalDate getFechaCosecha() {
        return fechaSiembra.plusDays(diasHastaCosecha);
    }

    // quitamos espacios y pasamos a mayusculas para no duplicar bancales
    public static String normalizarBancal(String bancal) {
        return bancal == null ? null : bancal.trim().toUpperCase();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEspecie() {
        return especie;
    }

    public void setEspecie(String especie) {
        this.especie = especie;
    }

    public Familia getFamilia() {
        return familia;
    }

    public void setFamilia(Familia familia) {
        this.familia = familia;
    }

    public String getBancal() {
        return bancal;
    }

    public void setBancal(String bancal) {
        this.bancal = normalizarBancal(bancal);
    }

    public LocalDate getFechaSiembra() {
        return fechaSiembra;
    }

    public void setFechaSiembra(LocalDate fechaSiembra) {
        this.fechaSiembra = fechaSiembra;
    }

    public int getDiasHastaCosecha() {
        return diasHastaCosecha;
    }

    public void setDiasHastaCosecha(int diasHastaCosecha) {
        this.diasHastaCosecha = diasHastaCosecha;
    }

    public int getRiegoCadaDias() {
        return riegoCadaDias;
    }

    public void setRiegoCadaDias(int riegoCadaDias) {
        this.riegoCadaDias = riegoCadaDias;
    }

    public boolean isCosechado() {
        return cosechado;
    }

    public void setCosechado(boolean cosechado) {
        this.cosechado = cosechado;
    }

    public List<Tarea> getTareas() {
        if (tareas == null) {
            tareas = new ArrayList<>();
        }
        return tareas;
    }

    public void setTareas(List<Tarea> tareas) {
        this.tareas = tareas != null ? tareas : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cultivo)) return false;
        Cultivo cultivo = (Cultivo) o;
        return Objects.equals(id, cultivo.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}