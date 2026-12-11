package app;

import controller.Controller;
import model.BinaryRepository;
import model.IBackupIO;
import model.IRepository;
import model.JSONBackupIO;
import model.Model;
import view.BaseView;
import view.InteractiveView;

public class App {
    public static void main(String[] args) {
        boolean guardarCadaOperacion = false;
        boolean modoAscii = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--ascii" -> modoAscii = true;
                case "--save" -> {
                    if (i + 1 >= args.length) {
                        mostrarUsoYSalir();
                    }
                    String modoSave = args[++i];
                    if ("each".equalsIgnoreCase(modoSave)) {
                        guardarCadaOperacion = true;
                    } else if ("exit".equalsIgnoreCase(modoSave)) {
                        guardarCadaOperacion = false;
                    } else {
                        mostrarUsoYSalir();
                    }
                }
                default -> mostrarUsoYSalir();
            }
        }

        IRepository repositorio = new BinaryRepository();
        IBackupIO exportador = new JSONBackupIO();
        Model modelo = new Model(repositorio, exportador, guardarCadaOperacion);
        BaseView vista = new InteractiveView(modoAscii);
        Controller controlador = new Controller(modelo, vista);
        vista.setControlador(controlador);

        controlador.iniciar();
    }

    private static void mostrarUsoYSalir() {
        System.err.println("Parámetros no válidos.");
        System.err.println("Uso: java -jar germina.jar [--save each|exit] [--ascii]");
        System.exit(1);
    }
}