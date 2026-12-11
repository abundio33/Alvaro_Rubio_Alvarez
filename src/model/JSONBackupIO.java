package model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JSONBackupIO implements IBackupIO {
    private final Gson gson;

    // adaptador para que Gson pueda leer y escribir LocalDate sin fallar
    private static class LocalDateAdapter extends TypeAdapter<LocalDate> {
        @Override
        public void write(JsonWriter out, LocalDate fecha) throws IOException {
            out.value(fecha.toString());
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            return LocalDate.parse(in.nextString());
        }
    }

    public JSONBackupIO() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter().nullSafe())
                .create();
    }

    private Path resolverRutaEnHome(String nombreFichero) throws BackupIOException {
        if (nombreFichero == null || nombreFichero.trim().isEmpty()) {
            throw new BackupIOException("El nombre del fichero no puede estar vacío.");
        }
        return Paths.get(System.getProperty("user.home"), nombreFichero.trim());
    }

    @Override
    public void exportarCultivos(List<Cultivo> cultivos, String nombreFichero) throws BackupIOException {
        Path ruta = resolverRutaEnHome(nombreFichero);
        try (Writer writer = Files.newBufferedWriter(ruta, StandardCharsets.UTF_8)) {
            gson.toJson(cultivos, writer);
        } catch (IOException e) {
            throw new BackupIOException("No se pudo exportar el fichero JSON en " + ruta, e);
        }
    }

    @Override
    public List<Cultivo> importarCultivos(String nombreFichero) throws BackupIOException {
        Path ruta = resolverRutaEnHome(nombreFichero);
        if (!Files.exists(ruta)) {
            throw new BackupIOException("No existe el fichero " + ruta);
        }
        try (Reader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            Type tipoLista = new TypeToken<ArrayList<Cultivo>>() {}.getType();
            List<Cultivo> importados = gson.fromJson(reader, tipoLista);
            return importados != null ? importados : new ArrayList<>();
        } catch (IOException | JsonParseException e) {
            throw new BackupIOException("Error al leer o interpretar el fichero JSON: " + e.getMessage(), e);
        }
    }

    @Override
    public String getDescripcion() {
        return "JSON (.json)";
    }
}