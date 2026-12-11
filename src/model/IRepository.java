package model;

import java.util.ArrayList;

public interface IRepository {
    void cargar() throws RepositoryException;
    void guardar() throws RepositoryException;
    Cultivo agregarCultivo(Cultivo c) throws RepositoryException;
    void eliminarCultivo(Cultivo c) throws RepositoryException;
    void modificarCultivo(Cultivo c) throws RepositoryException;
    ArrayList<Cultivo> getTodosLosCultivos() throws RepositoryException;
}