package view;

import controller.Controller;
import es.usal.progiii.calendar.ConsoleCalendar;
import es.usal.progiii.calendar.EventStyle;
import model.Cultivo;
import model.RepositoryException;
import model.Tarea;
import model.TareaCultivo;
import model.TipoTarea;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Scanner;

public class CalendarMenu {
    private final ConsoleCalendar calendario;
    private LocalDate referencia;
    private String filtroBancal;
    private TipoTarea filtroTipo;
    private boolean vistaSemanal;

    private final Controller controlador;
    private final Scanner scanner;

    public CalendarMenu(Controller controlador, Scanner scanner, boolean modoAscii) {
        this.controlador = controlador;
        this.scanner = scanner;
        this.calendario = new ConsoleCalendar();
        this.calendario.setModoAscii(modoAscii);
        this.referencia = controlador.hoy();
        this.filtroBancal = null;
        this.filtroTipo = null;
        this.vistaSemanal = false;
    }

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            dibujarCalendario();
            mostrarOpciones();
            int opcion = leerEntero("Opción: ", 0, 9);

            switch (opcion) {
                case 1 -> vistaSemanal = false;
                case 2 -> vistaSemanal = true;
                case 3 -> referencia = vistaSemanal ? referencia.minusWeeks(1) : referencia.minusMonths(1);
                case 4 -> referencia = vistaSemanal ? referencia.plusWeeks(1) : referencia.plusMonths(1);
                case 5 -> referencia = leerFecha("Introduce la fecha (dd/MM/yyyy o yyyy-MM-dd): ");
                case 6 -> referencia = controlador.hoy();
                case 7 -> seleccionarFiltroBancal();
                case 8 -> seleccionarFiltroTipo();
                case 9 -> {
                    filtroBancal = null;
                    filtroTipo = null;
                }
                case 0 -> volver = true;
            }
        }
    }

    private void dibujarCalendario() {
        calendario.limpiarEventos();
        LocalDate hoy = controlador.hoy();
        calendario.setHoy(hoy);

        String textoBancal = (filtroBancal == null) ? "todos" : filtroBancal;
        String textoTipo = (filtroTipo == null) ? "todos" : filtroTipo.name();
        calendario.setSubtitulo("Bancal: " + textoBancal + " | Tipo: " + textoTipo);

        // sacamos el rango de fechas segun sea vista semanal o mensual
        LocalDate desde;
        LocalDate hasta;
        if (vistaSemanal) {
            desde = referencia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            hasta = desde.plusDays(6);
        } else {
            YearMonth ym = YearMonth.from(referencia);
            desde = ym.atDay(1);
            hasta = ym.atEndOfMonth();
        }

        try {
            List<TareaCultivo> tareas = controlador.getTareas(desde, hasta, filtroBancal, filtroTipo);
            for (TareaCultivo tc : tareas) {
                Tarea t = tc.getTarea();
                Cultivo c = tc.getCultivo();

                EventStyle estilo;
                if (t.isCompletada()) {
                    estilo = EventStyle.COMPLETADO;
                } else if (t.isAtrasada(hoy)) {
                    estilo = EventStyle.ATRASADO;
                } else {
                    estilo = EventStyle.NORMAL;
                }

                String textoEvento = t.getTipo().name() + " " + c.getEspecie() + " (" + c.getBancal() + ")";
                calendario.agregarEvento(t.getFecha(), textoEvento, estilo);
            }
        } catch (RepositoryException e) {
            System.err.println("[ERROR] No se pudieron obtener las tareas del calendario: " + e.getMessage());
        }

        System.out.println();
        if (vistaSemanal) {
            calendario.imprimirSemana(referencia);
        } else {
            calendario.imprimirMes(YearMonth.from(referencia));
        }
    }

    private void mostrarOpciones() {
        System.out.println("\nCALENDARIO");
        System.out.println("1. Vista mensual        2. Vista semanal");
        System.out.println("3. Anterior             4. Siguiente");
        System.out.println("5. Ir a una fecha       6. Volver a hoy");
        System.out.println("7. Filtrar por bancal   8. Filtrar por tipo de tarea");
        System.out.println("9. Quitar filtros       0. Volver al menú principal");
    }

    private void seleccionarFiltroBancal() {
        try {
            List<String> bancales = controlador.getBancales();
            if (bancales.isEmpty()) {
                System.out.println("No hay bancales registrados todavía.");
                return;
            }
            System.out.println("Bancales disponibles:");
            for (int i = 0; i < bancales.size(); i++) {
                System.out.println((i + 1) + ". " + bancales.get(i));
            }
            System.out.println("0. Cancelar");
            int sel = leerEntero("Elige un bancal: ", 0, bancales.size());
            if (sel > 0) {
                filtroBancal = bancales.get(sel - 1);
            }
        } catch (RepositoryException e) {
            System.err.println("[ERROR] " + e.getMessage());
        }
    }

    private void seleccionarFiltroTipo() {
        TipoTarea[] tipos = TipoTarea.values();
        System.out.println("Tipos de tarea:");
        for (int i = 0; i < tipos.length; i++) {
            System.out.println((i + 1) + ". " + tipos[i].name());
        }
        System.out.println("0. Cancelar");
        int sel = leerEntero("Elige un tipo: ", 0, tipos.length);
        if (sel > 0) {
            filtroTipo = tipos[sel - 1];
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
                System.out.println("Introduce un número entre " + min + " y " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Entrada no válida. Escribe un número entero.");
            }
        }
    }

    private LocalDate leerFecha(String mensaje) {
        DateTimeFormatter formatoEsp = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        while (true) {
            System.out.print(mensaje);
            String texto = scanner.nextLine().trim();
            try {
                if (texto.contains("/")) {
                    return LocalDate.parse(texto, formatoEsp);
                }
                return LocalDate.parse(texto);
            } catch (DateTimeParseException e) {
                System.out.println("Formato de fecha incorrecto. Usa dd/MM/yyyy (ej. 15/11/2026) o yyyy-MM-dd.");
            }
        }
    }
}