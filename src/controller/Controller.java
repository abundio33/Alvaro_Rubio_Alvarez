package controller;

import model.BackupIOException;
import model.Cultivo;
import model.Familia;
import model.HuertoException;
import model.Model;
import model.RepositoryException;
import model.Tarea;
import model.TareaCultivo;
import model.TipoTarea;
import view.BaseView;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class Controller {
    private final Model modelo;
    private final BaseView vista;

    public Controller(Model modelo, BaseView vista) {
        this.modelo = modelo;
        this.vista = vista;
        if (this.vista != null) {
            this.vista.setControlador(this);
        }
    }

    public void iniciar() {
        try {
            int cargados = modelo.cargarDatos();
            if (cargados < 0) {
                vista.mostrarMensaje("No se ha encontrado fichero de datos previo. Parece la primera ejecución.");
            } else {
                vista.mostrarMensaje("Datos cargados correctamente (" + cargados + " cultivo(s)).");
            }
        } catch (RepositoryException e) {
            vista.mostrarError("No se pudieron cargar los datos previos: " + e.getMessage());
        }

        vista.iniciar();
        finalizar();
    }

    public void finalizar() {
        try {
            modelo.guardarDatos();
            vista.mostrarMensaje("Estado de la aplicación guardado correctamente.");
        } catch (RepositoryException e) {
            vista.mostrarError("Error al guardar el estado final: " + e.getMessage());
        }
        vista.finalizar();
    }

    public LocalDate hoy() {
        return LocalDate.now();
    }

    public List<Cultivo> getConflictosRotacion(String bancal, Familia familia, LocalDate fechaSiembra)
            throws RepositoryException {
        return modelo.getConflictosRotacion(bancal, familia, fechaSiembra);
    }

    public List<Cultivo> getConflictosRotacion(String bancal, Familia familia, LocalDate fechaSiembra, UUID excluirId)
            throws RepositoryException {
        return modelo.getConflictosRotacion(bancal, familia, fechaSiembra, excluirId);
    }

    public Cultivo agregarCultivo(String especie, Familia familia, String bancal,
                                  LocalDate fechaSiembra, int diasHastaCosecha, int riegoCadaDias)
            throws HuertoException, RepositoryException {
        return modelo.agregarCultivo(especie, familia, bancal, fechaSiembra, diasHastaCosecha, riegoCadaDias);
    }

    public void modificarCultivo(Cultivo cultivo, String especie, Familia familia, String bancal,
                                 LocalDate fechaSiembra, int diasHastaCosecha, int riegoCadaDias)
            throws HuertoException, RepositoryException {
        modelo.modificarCultivo(cultivo, especie, familia, bancal, fechaSiembra, diasHastaCosecha, riegoCadaDias);
    }

    public void eliminarCultivo(Cultivo cultivo) throws HuertoException, RepositoryException {
        modelo.eliminarCultivo(cultivo);
    }

    public List<Cultivo> getCultivosOrdenadosPorSiembra() throws RepositoryException {
        return modelo.getCultivosOrdenadosPorSiembra();
    }

    public List<Cultivo> getCultivosPorBancal(String bancal) throws RepositoryException {
        return modelo.getCultivosPorBancal(bancal);
    }

    public List<String> getBancales() throws RepositoryException {
        return modelo.getBancales();
    }

    public List<Tarea> getTareasOrdenadas(Cultivo cultivo) {
        return modelo.getTareasOrdenadas(cultivo);
    }

    public void agregarTareaManual(Cultivo cultivo, TipoTarea tipo, LocalDate fecha, String descripcion)
            throws HuertoException, RepositoryException {
        modelo.agregarTareaManual(cultivo, tipo, fecha, descripcion);
    }

    public void cambiarEstadoTarea(Cultivo cultivo, Tarea tarea, boolean completada)
            throws HuertoException, RepositoryException {
        modelo.cambiarEstadoTarea(cultivo, tarea, completada);
    }

    public void modificarTarea(Cultivo cultivo, Tarea tarea, TipoTarea tipo, LocalDate fecha, String descripcion)
            throws HuertoException, RepositoryException {
        modelo.modificarTarea(cultivo, tarea, tipo, fecha, descripcion);
    }

    public void eliminarTarea(Cultivo cultivo, Tarea tarea) throws HuertoException, RepositoryException {
        modelo.eliminarTarea(cultivo, tarea);
    }

    public List<TareaCultivo> getTareasPendientesAgenda() throws RepositoryException {
        return modelo.getTareasPendientesAgenda(hoy());
    }

    public List<TareaCultivo> getTareas(LocalDate desde, LocalDate hasta, String bancal, TipoTarea tipo)
            throws RepositoryException {
        return modelo.getTareas(desde, hasta, bancal, tipo);
    }

    public void exportarCultivos(String nombreFichero) throws RepositoryException, BackupIOException {
        modelo.exportarCultivos(nombreFichero);
    }

    public int importarCultivos(String nombreFichero) throws RepositoryException, BackupIOException {
        return modelo.importarCultivos(nombreFichero);
    }
}