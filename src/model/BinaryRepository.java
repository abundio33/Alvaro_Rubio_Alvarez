package model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;

public class BinaryRepository implements IRepository {
    private ArrayList<Cultivo> cultivos;
    private final Path rutaFichero;
    private boolean ficheroPrevioExiste;

    public BinaryRepository() {
        this.cultivos = new ArrayList<>();
        this.rutaFichero = Paths.get(System.getProperty("user.home"), "germina.bin");
        this.ficheroPrevioExiste = false;
    }

    public boolean existeFicheroPrevio() {
        return ficheroPrevioExiste;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void cargar() throws RepositoryException {
        if (!Files.exists(rutaFichero)) {
            this.ficheroPrevioExiste = false;
            this.cultivos = new ArrayList<>();
            return;
        }
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(rutaFichero))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList<?>) {
                this.cultivos = (ArrayList<Cultivo>) obj;
                this.ficheroPrevioExiste = true;
            } else {
                throw new RepositoryException("El formato del fichero germina.bin no es válido.");
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RepositoryException("Error al cargar los datos desde " + rutaFichero, e);
        }
    }

    @Override
    public void guardar() throws RepositoryException {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(rutaFichero))) {
            oos.writeObject(cultivos);
        } catch (IOException e) {
            throw new RepositoryException("Error al guardar los datos en " + rutaFichero, e);
        }
    }

    @Override
    public Cultivo agregarCultivo(Cultivo c) throws RepositoryException {
        if (c == null) {
            throw new RepositoryException("No se puede guardar un cultivo nulo.");
        }
        cultivos.add(c);
        return c;
    }

    @Override
    public void eliminarCultivo(Cultivo c) throws RepositoryException {
        if (c == null || !cultivos.remove(c)) {
            throw new RepositoryException("No se ha encontrado el cultivo a eliminar.");
        }
    }

    @Override
    public void modificarCultivo(Cultivo c) throws RepositoryException {
        if (c == null) {
            throw new RepositoryException("El cultivo a modificar es nulo.");
        }
        int indice = cultivos.indexOf(c);
        if (indice == -1) {
            throw new RepositoryException("No se ha encontrado el cultivo en el repositorio.");
        }
        cultivos.set(indice, c);
    }

    @Override
    public ArrayList<Cultivo> getTodosLosCultivos() throws RepositoryException {
        return new ArrayList<>(cultivos);
    }
}