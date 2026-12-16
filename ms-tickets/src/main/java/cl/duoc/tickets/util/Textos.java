package cl.duoc.tickets.util;

import java.text.Normalizer;

public final class Textos {

    private Textos() {}

    /** "Concierto Año Nuevo" -> "concierto-ano-nuevo" (para armar rutas en S3). */
    public static String slug(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
