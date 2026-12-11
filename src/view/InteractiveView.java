package view;

import model.BackupIOException;
import model.Cultivo;
import model.Familia;
import model.HuertoException;
import model.RepositoryException;
import model.Tarea;
import model.TareaCultivo;
import model.TipoTarea;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class InteractiveView extends BaseView {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Scanner scanner;
    private final boolean modoAscii;

    public InteractiveView() {
        this(false);
    }

    public InteractiveView(boolean modoAscii) {
        this.scanner = new Scanner(System.in);
        this.modoAscii = modoAscii;
    }

    @Override
    public void iniciar() {
        System.out.println("==========================================");
        System.out.println("   GERMINA - Gestor de Huertos y Tareas   ");
        System.out.println("==========================================");

        boolean salir = false;
        while (!salir) {
            System.out.println("\nMENÚ PRINCIPAL");
            System.out.println("1. Gestión de cultivos");
            System.out.println("2. Agenda (próximos 7 días y atrasadas)");
            System.out.println("3. Calendario");
            System.out.println("4. Exportar / Importar JSON");
            System.out.println("0. Salir");

            int opcion = leerEntero("Selecciona una opción: ", 0, 4);
            switch (opcion) {
                case 1 -> menuCultivos();
                case 2 -> menuAgenda();
                case 3 -> new CalendarMenu(controlador, scanner, modoAscii).ejecutar();
                case 4 -> menuBackupJSON();
                case 0 -> salir = true;
            }
        }
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        System.out.println("[INFO] " + mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        System.err.println("[ERROR] " + mensaje);
    }

    @Override
    public void finalizar() {
        System.out.println("Cerrando Germina. ¡Hasta pronto!");
    }

    private void menuCultivos() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- GESTIÓN DE CULTIVOS ---");
            System.out.println("1. Nuevo cultivo");
            System.out.println("2. Listar todos los cultivos (por fecha de siembra)");
            System.out.println("3. Listar cultivos por bancal");
            System.out.println("0. Volver");

            int op = leerEntero("Opción: ", 0, 3);
            switch (op) {
                case 1 -> altaCultivo();
                case 2 -> listarTodosCultivos();
                case 3 -> listarCultivosPorBancal();
                case 0 -> volver = true;
            }
        }
    }

    private void altaCultivo() {
        try {
            System.out.println("\n--- NUEVO CULTIVO ---");
            String especie = leerTextoNoVacio("Especie (ej. Tomate): ");
            Familia familia = seleccionarFamilia();
            String bancal = seleccionarOIntroducirBancal();
            LocalDate fechaSiembra = leerFecha("Fecha de siembra (dd/MM/yyyy): ");
            int diasCosecha = leerEntero("Días hasta la cosecha (1-730): ", 1, 730);
            int riegoCada = leerEntero("Regar cada cuántos días (1-" + diasCosecha + "): ", 1, diasCosecha);

            // comprobamos si hubo la misma familia en ese bancal en menos de 3 años
            List<Cultivo> conflictos = controlador.getConflictosRotacion(bancal, familia, fechaSiembra);
            if (!conflictos.isEmpty()) {
                System.out.println("\n[AVISO DE ROTACIÓN] En el bancal " + Cultivo.normalizarBancal(bancal)
                        + " ya hay cultivos de la familia " + familia.name() + " en un margen de 3 años:");
                for (Cultivo c : conflictos) {
                    System.out.println("  - " + c.getEspecie() + " (siembra: " + c.getFechaSiembra().format(FORMATO_FECHA) + ")");
                }
                if (!leerConfirmacion("¿Deseas continuar igualmente con la siembra? (s/n): ")) {
                    mostrarMensaje("Alta de cultivo cancelada.");
                    return;
                }
            }

            Cultivo creado = controlador.agregarCultivo(especie, familia, bancal, fechaSiembra, diasCosecha, riegoCada);
            mostrarMensaje("Cultivo '" + creado.getEspecie() + "' añadido con "
                    + creado.getTareas().size() + " tareas generadas.");
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void listarTodosCultivos() {
        try {
            List<Cultivo> lista = controlador.getCultivosOrdenadosPorSiembra();
            mostrarListadoYSeleccionarDetalle(lista, "TODOS LOS CULTIVOS");
        } catch (RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void listarCultivosPorBancal() {
        try {
            List<String> bancales = controlador.getBancales();
            if (bancales.isEmpty()) {
                mostrarMensaje("No hay ningún bancal registrado todavía.");
                return;
            }
            System.out.println("\nBancales existentes:");
            for (int i = 0; i < bancales.size(); i++) {
                System.out.println((i + 1) + ". " + bancales.get(i));
            }
            System.out.println("0. Cancelar");
            int sel = leerEntero("Elige bancal: ", 0, bancales.size());
            if (sel == 0) {
                return;
            }
            String bancalElegido = bancales.get(sel - 1);
            List<Cultivo> lista = controlador.getCultivosPorBancal(bancalElegido);
            mostrarListadoYSeleccionarDetalle(lista, "CULTIVOS EN BANCAL " + bancalElegido);
        } catch (RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void mostrarListadoYSeleccionarDetalle(List<Cultivo> lista, String titulo) {
        if (lista.isEmpty()) {
            mostrarMensaje("No hay cultivos para mostrar.");
            return;
        }
        System.out.println("\n--- " + titulo + " ---");
        for (int i = 0; i < lista.size(); i++) {
            Cultivo c = lista.get(i);
            String estado = c.isCosechado() ? "Cosechado" : "En cultivo";
            System.out.printf("%d. %s [%s] | Bancal: %s | Siembra: %s | Cosecha: %s (%s)%n",
                    i + 1, c.getEspecie(), c.getFamilia().name(), c.getBancal(),
                    c.getFechaSiembra().format(FORMATO_FECHA),
                    c.getFechaCosecha().format(FORMATO_FECHA), estado);
        }
        System.out.println("0. Volver");
        int sel = leerEntero("Selecciona un cultivo para ver su detalle: ", 0, lista.size());
        if (sel > 0) {
            detalleCultivo(lista.get(sel - 1));
        }
    }

    private void detalleCultivo(Cultivo cultivo) {
        boolean volver = false;
        LocalDate hoy = controlador.hoy();

        while (!volver) {
            System.out.println("\n==========================================");
            System.out.println("DETALLE DE CULTIVO: " + cultivo.getEspecie().toUpperCase());
            System.out.println("==========================================");
            System.out.println("ID interno:          " + cultivo.getId());
            System.out.println("Familia botánica:    " + cultivo.getFamilia().name());
            System.out.println("Bancal:              " + cultivo.getBancal());
            System.out.println("Fecha de siembra:    " + cultivo.getFechaSiembra().format(FORMATO_FECHA));
            System.out.println("Días hasta cosecha:  " + cultivo.getDiasHastaCosecha());
            System.out.println("Fecha prev. cosecha: " + cultivo.getFechaCosecha().format(FORMATO_FECHA));
            System.out.println("Riego cada:          " + cultivo.getRiegoCadaDias() + " día(s)");
            System.out.println("Estado:              " + (cultivo.isCosechado() ? "COSECHADO" : "EN CULTIVO"));

            List<Tarea> tareas = controlador.getTareasOrdenadas(cultivo);
            System.out.println("\nTareas del cultivo (" + tareas.size() + "):");
            for (int i = 0; i < tareas.size(); i++) {
                Tarea t = tareas.get(i);
                String marcaEstado;
                if (t.isCompletada()) {
                    marcaEstado = "[COMPLETADA]";
                } else if (t.isAtrasada(hoy)) {
                    marcaEstado = "[ATRASADA]  ";
                } else {
                    marcaEstado = "[PENDIENTE] ";
                }
                String origen = t.isGenerada() ? "(Auto)" : "(Manual)";
                System.out.printf("  %d. %s %s %-12s %s - %s%n",
                        i + 1, t.getFecha().format(FORMATO_FECHA), marcaEstado,
                        t.getTipo().name(), origen, t.getDescripcion());
            }

            System.out.println("\nOpciones:");
            System.out.println("1. Modificar datos del cultivo");
            System.out.println("2. Añadir tarea manual");
            System.out.println("3. Gestionar una tarea");
            System.out.println("4. Eliminar cultivo");
            System.out.println("0. Volver");

            int op = leerEntero("Opción: ", 0, 4);
            switch (op) {
                case 1 -> modificarCultivo(cultivo);
                case 2 -> anadirTareaManual(cultivo);
                case 3 -> gestionarTarea(cultivo, tareas);
                case 4 -> {
                    if (eliminarCultivo(cultivo)) {
                        volver = true;
                    }
                }
                case 0 -> volver = true;
            }
        }
    }

    private void modificarCultivo(Cultivo cultivo) {
        try {
            System.out.println("\n--- MODIFICAR CULTIVO ---");
            String especie = leerTextoNoVacio("Nueva especie [" + cultivo.getEspecie() + "]: ");
            Familia familia = seleccionarFamilia();
            String bancal = seleccionarOIntroducirBancal();
            LocalDate fechaSiembra = leerFecha("Nueva fecha de siembra (dd/MM/yyyy): ");
            int diasCosecha = leerEntero("Días hasta la cosecha (1-730): ", 1, 730);
            int riegoCada = leerEntero("Regar cada cuántos días (1-" + diasCosecha + "): ", 1, diasCosecha);

            List<Cultivo> conflictos = controlador.getConflictosRotacion(bancal, familia, fechaSiembra, cultivo.getId());
            if (!conflictos.isEmpty()) {
                System.out.println("\n[AVISO DE ROTACIÓN] Conflicto detectado en el bancal "
                        + Cultivo.normalizarBancal(bancal) + " con:");
                for (Cultivo c : conflictos) {
                    System.out.println("  - " + c.getEspecie() + " (" + c.getFechaSiembra().format(FORMATO_FECHA) + ")");
                }
                if (!leerConfirmacion("¿Deseas guardar los cambios igualmente? (s/n): ")) {
                    mostrarMensaje("Modificación cancelada.");
                    return;
                }
            }

            controlador.modificarCultivo(cultivo, especie, familia, bancal, fechaSiembra, diasCosecha, riegoCada);
            mostrarMensaje("Cultivo actualizado correctamente.");
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void anadirTareaManual(Cultivo cultivo) {
        try {
            System.out.println("\n--- NUEVA TAREA MANUAL ---");
            TipoTarea tipo = seleccionarTipoTarea();
            LocalDate fecha = leerFecha("Fecha de la tarea (dd/MM/yyyy): ");
            String desc = leerTextoNoVacio("Descripción: ");
            controlador.agregarTareaManual(cultivo, tipo, fecha, desc);
            mostrarMensaje("Tarea manual añadida.");
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void gestionarTarea(Cultivo cultivo, List<Tarea> tareas) {
        if (tareas.isEmpty()) {
            mostrarMensaje("Este cultivo no tiene tareas.");
            return;
        }
        int sel = leerEntero("Selecciona el número de tarea (0 para cancelar): ", 0, tareas.size());
        if (sel == 0) {
            return;
        }
        Tarea tarea = tareas.get(sel - 1);

        System.out.println("\nTarea seleccionada: " + tarea.getTipo() + " (" + tarea.getFecha().format(FORMATO_FECHA) + ")");
        System.out.println("1. Marcar como " + (tarea.isCompletada() ? "PENDIENTE" : "COMPLETADA"));
        System.out.println("2. Modificar tarea");
        System.out.println("3. Eliminar tarea");
        System.out.println("0. Cancelar");

        int op = leerEntero("Opción: ", 0, 3);
        try {
            switch (op) {
                case 1 -> {
                    controlador.cambiarEstadoTarea(cultivo, tarea, !tarea.isCompletada());
                    mostrarMensaje("Estado de la tarea actualizado.");
                }
                case 2 -> {
                    TipoTarea nuevoTipo = seleccionarTipoTarea();
                    LocalDate nuevaFecha = leerFecha("Nueva fecha (dd/MM/yyyy): ");
                    String nuevaDesc = leerTextoNoVacio("Nueva descripción: ");
                    controlador.modificarTarea(cultivo, tarea, nuevoTipo, nuevaFecha, nuevaDesc);
                    mostrarMensaje("Tarea modificada.");
                }
                case 3 -> {
                    if (leerConfirmacion("¿Seguro que deseas eliminar esta tarea? (s/n): ")) {
                        controlador.eliminarTarea(cultivo, tarea);
                        mostrarMensaje("Tarea eliminada.");
                    }
                }
                case 0 -> { }
            }
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private boolean eliminarCultivo(Cultivo cultivo) {
        if (!leerConfirmacion("¿Seguro que deseas eliminar '" + cultivo.getEspecie()
                + "' y todas sus tareas? (s/n): ")) {
            return false;
        }
        try {
            controlador.eliminarCultivo(cultivo);
            mostrarMensaje("Cultivo eliminado.");
            return true;
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
            return false;
        }
    }

    private void menuAgenda() {
        try {
            LocalDate hoy = controlador.hoy();
            List<TareaCultivo> pendientes = controlador.getTareasPendientesAgenda();
            if (pendientes.isEmpty()) {
                mostrarMensaje("No hay tareas pendientes para los próximos 7 días ni atrasadas.");
                return;
            }

            System.out.println("\n--- AGENDA (ATRASADAS Y PRÓXIMOS 7 DÍAS) ---");
            for (int i = 0; i < pendientes.size(); i++) {
                TareaCultivo tc = pendientes.get(i);
                Tarea t = tc.getTarea();
                Cultivo c = tc.getCultivo();
                String aviso = t.isAtrasada(hoy) ? "[ATRASADA] " : "           ";
                System.out.printf("%d. %s %s %-12s | %s (%s) - %s%n",
                        i + 1, t.getFecha().format(FORMATO_FECHA), aviso,
                        t.getTipo().name(), c.getEspecie(), c.getBancal(), t.getDescripcion());
            }
            System.out.println("0. Volver");

            int sel = leerEntero("Selecciona una tarea para marcarla como completada (0 para volver): ",
                    0, pendientes.size());
            if (sel > 0) {
                TareaCultivo elegida = pendientes.get(sel - 1);
                controlador.cambiarEstadoTarea(elegida.getCultivo(), elegida.getTarea(), true);
                mostrarMensaje("Tarea marcada como completada.");
            }
        } catch (HuertoException | RepositoryException e) {
            mostrarError(e.getMessage());
        }
    }

    private void menuBackupJSON() {
        System.out.println("\n--- EXPORTAR / IMPORTAR JSON ---");
        System.out.println("1. Exportar cultivos a JSON (en carpeta personal)");
        System.out.println("2. Importar cultivos desde JSON (en carpeta personal)");
        System.out.println("0. Volver");

        int op = leerEntero("Opción: ", 0, 2);
        try {
            if (op == 1) {
                String nombre = leerTextoNoVacio("Nombre del fichero JSON (ej. germina_backup.json): ");
                controlador.exportarCultivos(nombre);
                mostrarMensaje("Cultivos exportados correctamente a " + nombre + " en tu carpeta home.");
            } else if (op == 2) {
                String nombre = leerTextoNoVacio("Nombre del fichero JSON a importar: ");
                int importados = controlador.importarCultivos(nombre);
                mostrarMensaje("Importación finalizada. Se han añadido " + importados + " cultivo(s) nuevo(s).");
            }
        } catch (RepositoryException | BackupIOException e) {
            mostrarError(e.getMessage());
        }
    }

    private Familia seleccionarFamilia() {
        Familia[] familias = Familia.values();
        System.out.println("Familias botánicas:");
        for (int i = 0; i < familias.length; i++) {
            System.out.println((i + 1) + ". " + familias[i].name() + " (" + familias[i].getEjemplos() + ")");
        }
        int sel = leerEntero("Elige familia: ", 1, familias.length);
        return familias[sel - 1];
    }

    private TipoTarea seleccionarTipoTarea() {
        TipoTarea[] tipos = TipoTarea.values();
        System.out.println("Tipos de tarea:");
        for (int i = 0; i < tipos.length; i++) {
            System.out.println((i + 1) + ". " + tipos[i].name());
        }
        int sel = leerEntero("Elige tipo: ", 1, tipos.length);
        return tipos[sel - 1];
    }

    private String seleccionarOIntroducirBancal() throws RepositoryException {
        List<String> existentes = controlador.getBancales();
        if (!existentes.isEmpty()) {
            System.out.println("Bancales existentes: " + String.join(", ", existentes));
        }
        return leerTextoNoVacio("Bancal (elige uno existente o escribe uno nuevo): ");
    }

    // metodos para leer por consola sin que salte excepcion si meten letras
    private String leerTextoNoVacio(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String texto = scanner.nextLine().trim();
            if (!texto.isEmpty()) {
                return texto;
            }
            System.out.println("El texto no puede quedar vacío.");
        }
    }

    private int leerEntero(String mensaje, int min, int max) {
        while (true) {
            System.out.print(mensaje);
            String linea = scanner.nextLine().trim();
            try {
                int valor = Integer.parseInt(linea);
                if (valor >= min && valor <= max) {
                    return valor;
                }
                System.out.println("Introduce un valor entre " + min + " y " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Entrada no válida. Introduce un número entero.");
            }
        }
    }

    private LocalDate leerFecha(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String texto = scanner.nextLine().trim();
            try {
                if (texto.contains("/")) {
                    return LocalDate.parse(texto, FORMATO_FECHA);
                }
                return LocalDate.parse(texto);
            } catch (DateTimeParseException e) {
                System.out.println("Fecha incorrecta. Usa el formato dd/MM/yyyy (ej. 01/11/2026) o yyyy-MM-dd.");
            }
        }
    }

    private boolean leerConfirmacion(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String resp = scanner.nextLine().trim().toLowerCase();
            if (resp.equals("s") || resp.equals("si") || resp.equals("sí")) {
                return true;
            }
            if (resp.equals("n") || resp.equals("no")) {
                return false;
            }
            System.out.println("Responde con 's' o 'n'.");
        }
    }
}