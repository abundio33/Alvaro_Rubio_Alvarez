package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public class Model {
    private final IRepository repositorio;
    private final IBackupIO exportador;
    private final boolean guardarCadaOperacion;

    public Model(IRepository repositorio, IBackupIO exportador, boolean guardarCadaOperacion) {
        this.repositorio = repositorio;
        this.exportador = exportador;
        this.guardarCadaOperacion = guardarCadaOperacion;
    }

    // devuelve -1 si no habia fichero previo (primera ejecucion)
    public int cargarDatos() throws RepositoryException {
        repositorio.cargar();
        if (repositorio instanceof BinaryRepository binRepo && !binRepo.existeFicheroPrevio()) {
            return -1;
        }
        return repositorio.getTodosLosCultivos().size();
    }

    public void guardarDatos() throws RepositoryException {
        repositorio.guardar();
    }

    private void guardarSiProcede() throws RepositoryException {
        if (guardarCadaOperacion) {
            repositorio.guardar();
        }
    }

    private void validarDatosCultivo(String especie, Familia familia, String bancal,
                                     LocalDate fechaSiembra, int diasHastaCosecha, int riegoCadaDias)
            throws HuertoException {
        if (especie == null || especie.trim().isEmpty()) {
            throw new HuertoException("La especie no puede estar vacía.");
        }
        if (familia == null) {
            throw new HuertoException("Debe seleccionarse una familia botánica.");
        }
        if (bancal == null || bancal.trim().isEmpty()) {
            throw new HuertoException("El bancal no puede estar vacío.");
        }
        if (fechaSiembra == null) {
            throw new HuertoException("La fecha de siembra es obligatoria.");
        }
        if (diasHastaCosecha < 1 || diasHastaCosecha > 730) {
            throw new HuertoException("Los días hasta la cosecha deben estar entre 1 y 730.");
        }
        if (riegoCadaDias < 1 || riegoCadaDias > diasHastaCosecha) {
            throw new HuertoException("La frecuencia de riego debe estar entre 1 y " + diasHastaCosecha + " días.");
        }
    }

    public List<Cultivo> getConflictosRotacion(String bancal, Familia familia, LocalDate fechaSiembra)
            throws RepositoryException {
        return getConflictosRotacion(bancal, familia, fechaSiembra, null);
    }

    public List<Cultivo> getConflictosRotacion(String bancal, Familia familia, LocalDate fechaSiembra, UUID excluirId)
            throws RepositoryException {
        List<Cultivo> conflictos = new ArrayList<>();
        if (familia == null || familia == Familia.OTRAS || bancal == null || fechaSiembra == null) {
            return conflictos;
        }

        String bancalNorm = Cultivo.normalizarBancal(bancal);
        LocalDate limiteInferior = fechaSiembra.minusYears(3);
        LocalDate limiteSuperior = fechaSiembra.plusYears(3);

        for (Cultivo c : repositorio.getTodosLosCultivos()) {
            if (excluirId != null && c.getId().equals(excluirId)) {
                continue;
            }
            if (bancalNorm.equals(c.getBancal()) && c.getFamilia() == familia) {
                LocalDate f = c.getFechaSiembra();
                if (f.isAfter(limiteInferior) && f.isBefore(limiteSuperior)) {
                    conflictos.add(c);
                }
            }
        }
        return conflictos;
    }

    public Cultivo agregarCultivo(String especie, Familia familia, String bancal,
                                  LocalDate fechaSiembra, int diasHastaCosecha, int riegoCadaDias)
            throws HuertoException, RepositoryException {
        validarDatosCultivo(especie, familia, bancal, fechaSiembra, diasHastaCosecha, riegoCadaDias);

        Cultivo nuevo = new Cultivo(especie.trim(), familia, bancal, fechaSiembra, diasHastaCosecha, riegoCadaDias);
        generarTareasAutomaticas(nuevo);

        repositorio.agregarCultivo(nuevo);
        guardarSiProcede();
        return nuevo;
    }

    private void generarTareasAutomaticas(Cultivo c) {
        LocalDate siembra = c.getFechaSiembra();
        LocalDate cosecha = c.getFechaCosecha();

        c.getTareas().add(new Tarea(TipoTarea.SIEMBRA, siembra, "Siembra de " + c.getEspecie(), true));

        // los riegos no pisan ni el dia de siembra ni el de cosecha
        for (int dia = c.getRiegoCadaDias(); dia < c.getDiasHastaCosecha(); dia += c.getRiegoCadaDias()) {
            c.getTareas().add(new Tarea(TipoTarea.RIEGO, siembra.plusDays(dia),
                    "Riego de " + c.getEspecie(), true));
        }

        LocalDate fechaAbonado = siembra.plusDays(c.getDiasHastaCosecha() / 2L);
        c.getTareas().add(new Tarea(TipoTarea.ABONADO, fechaAbonado, "Abonado de " + c.getEspecie(), true));

        c.getTareas().add(new Tarea(TipoTarea.COSECHA, cosecha, "Cosecha de " + c.getEspecie(), true));
    }

    public void modificarCultivo(Cultivo cultivo, String nuevaEspecie, Familia nuevaFamilia, String nuevoBancal,
                                 LocalDate nuevaSiembra, int nuevosDiasCosecha, int nuevoRiegoCadaDias)
            throws HuertoException, RepositoryException {
        if (cultivo == null) {
            throw new HuertoException("El cultivo seleccionado no existe.");
        }
        validarDatosCultivo(nuevaEspecie, nuevaFamilia, nuevoBancal, nuevaSiembra, nuevosDiasCosecha, nuevoRiegoCadaDias);

        boolean cambiaPlanificacion = !cultivo.getEspecie().equals(nuevaEspecie.trim())
                || !cultivo.getFechaSiembra().equals(nuevaSiembra)
                || cultivo.getDiasHastaCosecha() != nuevosDiasCosecha
                || cultivo.getRiegoCadaDias() != nuevoRiegoCadaDias;

        cultivo.setEspecie(nuevaEspecie.trim());
        cultivo.setFamilia(nuevaFamilia);
        cultivo.setBancal(nuevoBancal);
        cultivo.setFechaSiembra(nuevaSiembra);
        cultivo.setDiasHastaCosecha(nuevosDiasCosecha);
        cultivo.setRiegoCadaDias(nuevoRiegoCadaDias);

        if (cambiaPlanificacion) {
            // borramos solo las tareas generadas que sigan pendientes
            cultivo.getTareas().removeIf(t -> t.isGenerada() && !t.isCompletada());

            boolean siembraCompletada = false;
            boolean abonadoCompletado = false;
            boolean cosechaCompletada = false;
            Set<LocalDate> fechasRiegoCompletado = new HashSet<>();

            for (Tarea t : cultivo.getTareas()) {
                if (t.isCompletada()) {
                    if (t.getTipo() == TipoTarea.SIEMBRA) siembraCompletada = true;
                    else if (t.getTipo() == TipoTarea.ABONADO) abonadoCompletado = true;
                    else if (t.getTipo() == TipoTarea.COSECHA) cosechaCompletada = true;
                    else if (t.getTipo() == TipoTarea.RIEGO) fechasRiegoCompletado.add(t.getFecha());
                }
            }

            if (!siembraCompletada) {
                cultivo.getTareas().add(new Tarea(TipoTarea.SIEMBRA, nuevaSiembra,
                        "Siembra de " + cultivo.getEspecie(), true));
            }

            for (int dia = nuevoRiegoCadaDias; dia < nuevosDiasCosecha; dia += nuevoRiegoCadaDias) {
                LocalDate fechaRiego = nuevaSiembra.plusDays(dia);
                if (!fechasRiegoCompletado.contains(fechaRiego)) {
                    cultivo.getTareas().add(new Tarea(TipoTarea.RIEGO, fechaRiego,
                            "Riego de " + cultivo.getEspecie(), true));
                }
            }

            if (!abonadoCompletado) {
                LocalDate fechaAbonado = nuevaSiembra.plusDays(nuevosDiasCosecha / 2L);
                cultivo.getTareas().add(new Tarea(TipoTarea.ABONADO, fechaAbonado,
                        "Abonado de " + cultivo.getEspecie(), true));
            }

            if (!cosechaCompletada) {
                cultivo.getTareas().add(new Tarea(TipoTarea.COSECHA, cultivo.getFechaCosecha(),
                        "Cosecha de " + cultivo.getEspecie(), true));
            }

            actualizarEstadoCosechado(cultivo);
        }

        repositorio.modificarCultivo(cultivo);
        guardarSiProcede();
    }

    public void eliminarCultivo(Cultivo cultivo) throws HuertoException, RepositoryException {
        if (cultivo == null) {
            throw new HuertoException("No se ha indicado ningún cultivo para eliminar.");
        }
        repositorio.eliminarCultivo(cultivo);
        guardarSiProcede();
    }

    public List<Cultivo> getCultivosOrdenadosPorSiembra() throws RepositoryException {
        List<Cultivo> lista = repositorio.getTodosLosCultivos();
        lista.sort(Comparator.comparing(Cultivo::getFechaSiembra).reversed());
        return lista;
    }

    public List<Cultivo> getCultivosPorBancal(String bancal) throws RepositoryException {
        String bancalNorm = Cultivo.normalizarBancal(bancal);
        List<Cultivo> filtrados = new ArrayList<>();
        for (Cultivo c : repositorio.getTodosLosCultivos()) {
            if (bancalNorm != null && bancalNorm.equals(c.getBancal())) {
                filtrados.add(c);
            }
        }
        filtrados.sort(Comparator.comparing(Cultivo::getFechaSiembra).reversed());
        return filtrados;
    }

    public List<String> getBancales() throws RepositoryException {
        Set<String> bancales = new TreeSet<>();
        for (Cultivo c : repositorio.getTodosLosCultivos()) {
            if (c.getBancal() != null && !c.getBancal().isEmpty()) {
                bancales.add(c.getBancal());
            }
        }
        return new ArrayList<>(bancales);
    }

    public List<Tarea> getTareasOrdenadas(Cultivo cultivo) {
        List<Tarea> copia = new ArrayList<>(cultivo.getTareas());
        copia.sort(Comparator.comparing(Tarea::getFecha));
        return copia;
    }

    public void agregarTareaManual(Cultivo cultivo, TipoTarea tipo, LocalDate fecha, String descripcion)
            throws HuertoException, RepositoryException {
        if (cultivo == null) {
            throw new HuertoException("Cultivo no válido.");
        }
        if (tipo == null) {
            throw new HuertoException("El tipo de tarea es obligatorio.");
        }
        if (fecha == null) {
            throw new HuertoException("La fecha de la tarea es obligatoria.");
        }
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new HuertoException("La descripción no puede estar vacía.");
        }

        Tarea nueva = new Tarea(tipo, fecha, descripcion.trim(), false);
        cultivo.getTareas().add(nueva);
        repositorio.modificarCultivo(cultivo);
        guardarSiProcede();
    }

    public void cambiarEstadoTarea(Cultivo cultivo, Tarea tarea, boolean completada)
            throws HuertoException, RepositoryException {
        validarPertenenciaTarea(cultivo, tarea);
        tarea.setCompletada(completada);
        actualizarEstadoCosechado(cultivo);
        repositorio.modificarCultivo(cultivo);
        guardarSiProcede();
    }

    public void modificarTarea(Cultivo cultivo, Tarea tarea, TipoTarea nuevoTipo,
                               LocalDate nuevaFecha, String nuevaDescripcion)
            throws HuertoException, RepositoryException {
        validarPertenenciaTarea(cultivo, tarea);
        if (nuevoTipo == null || nuevaFecha == null || nuevaDescripcion == null || nuevaDescripcion.trim().isEmpty()) {
            throw new HuertoException("Todos los datos de la tarea son obligatorios.");
        }
        tarea.setTipo(nuevoTipo);
        tarea.setFecha(nuevaFecha);
        tarea.setDescripcion(nuevaDescripcion.trim());
        actualizarEstadoCosechado(cultivo);
        repositorio.modificarCultivo(cultivo);
        guardarSiProcede();
    }

    public void eliminarTarea(Cultivo cultivo, Tarea tarea) throws HuertoException, RepositoryException {
        validarPertenenciaTarea(cultivo, tarea);
        cultivo.getTareas().remove(tarea);
        actualizarEstadoCosechado(cultivo);
        repositorio.modificarCultivo(cultivo);
        guardarSiProcede();
    }

    private void validarPertenenciaTarea(Cultivo cultivo, Tarea tarea) throws HuertoException {
        if (cultivo == null || tarea == null || !cultivo.getTareas().contains(tarea)) {
            throw new HuertoException("La tarea indicada no pertenece a ese cultivo.");
        }
    }

    private void actualizarEstadoCosechado(Cultivo cultivo) {
        boolean algunaCosechaHecha = false;
        for (Tarea t : cultivo.getTareas()) {
            if (t.getTipo() == TipoTarea.COSECHA && t.isCompletada()) {
                algunaCosechaHecha = true;
                break;
            }
        }
        cultivo.setCosechado(algunaCosechaHecha);
    }

    public List<TareaCultivo> getTareasPendientesAgenda(LocalDate hoy) throws RepositoryException {
        LocalDate limite = hoy.plusDays(7);
        List<TareaCultivo> resultado = new ArrayList<>();
        for (Cultivo c : repositorio.getTodosLosCultivos()) {
            for (Tarea t : c.getTareas()) {
                if (!t.isCompletada() && !t.getFecha().isAfter(limite)) {
                    resultado.add(new TareaCultivo(c, t));
                }
            }
        }
        resultado.sort(Comparator.comparing(tc -> tc.getTarea().getFecha()));
        return resultado;
    }

    public List<TareaCultivo> getTareas(LocalDate desde, LocalDate hasta, String bancal, TipoTarea tipo)
            throws RepositoryException {
        String bancalNorm = (bancal != null && !bancal.trim().isEmpty())
                ? Cultivo.normalizarBancal(bancal) : null;
        List<TareaCultivo> resultado = new ArrayList<>();

        for (Cultivo c : repositorio.getTodosLosCultivos()) {
            if (bancalNorm != null && !bancalNorm.equals(c.getBancal())) {
                continue;
            }
            for (Tarea t : c.getTareas()) {
                if (tipo != null && t.getTipo() != tipo) {
                    continue;
                }
                if (desde != null && t.getFecha().isBefore(desde)) {
                    continue;
                }
                if (hasta != null && t.getFecha().isAfter(hasta)) {
                    continue;
                }
                resultado.add(new TareaCultivo(c, t));
            }
        }
        resultado.sort(Comparator.comparing(tc -> tc.getTarea().getFecha()));
        return resultado;
    }

    public void exportarCultivos(String nombreFichero) throws RepositoryException, BackupIOException {
        exportador.exportarCultivos(repositorio.getTodosLosCultivos(), nombreFichero);
    }

    public int importarCultivos(String nombreFichero) throws RepositoryException, BackupIOException {
        List<Cultivo> importados = exportador.importarCultivos(nombreFichero);
        Set<UUID> idsExistentes = new HashSet<>();
        for (Cultivo actual : repositorio.getTodosLosCultivos()) {
            idsExistentes.add(actual.getId());
        }

        int anadidos = 0;
        for (Cultivo c : importados) {
            if (c.getId() == null) {
                c.setId(UUID.randomUUID());
            }
            if (!idsExistentes.contains(c.getId())) {
                c.setBancal(c.getBancal());
                if (c.getTareas() == null) {
                    c.setTareas(new ArrayList<>());
                }
                repositorio.agregarCultivo(c);
                idsExistentes.add(c.getId());
                anadidos++;
            }
        }

        if (anadidos > 0) {
            guardarSiProcede();
        }
        return anadidos;
    }
}