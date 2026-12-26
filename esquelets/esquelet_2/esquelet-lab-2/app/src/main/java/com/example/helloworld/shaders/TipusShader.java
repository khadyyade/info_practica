package com.example.helloworld.shaders;

/**
 * Catalog de shaders disponibles. Cada constant associa una etiqueta amb els
 * fitxers de codi font corresponents dins de la carpeta assets.
 *
 * Afegir un shader nou al projecte es tan senzill com afegir una constant aqui:
 * el GestorShaders recorre values() i els carrega tots automàticament, de manera
 * que no hi ha cap llista de noms duplicada enlloc.
 *
 * S'usa un enum en lloc de Strings perque aixi una etiqueta mal escrita es un
 * error de compilacio, no una sorpresa en temps d'execucio.
 */
public enum TipusShader {

    /** Color interpolat per vertex, sense llum.  */
    VERTEX_COLOR("shaders/vertex_color.ver", "shaders/vertex_color.fra"),

    /** Textura 2D mostrejada amb les coordenades del vertex, sense llum. */
    TEXTURA("shaders/textura.ver", "shaders/textura.fra");

    private final String rutaVertex;
    private final String rutaFragment;

    TipusShader(String rutaVertex, String rutaFragment) {
        this.rutaVertex = rutaVertex;
        this.rutaFragment = rutaFragment;
    }

    public String getRutaVertex() {
        return rutaVertex;
    }

    public String getRutaFragment() {
        return rutaFragment;
    }
}
