package com.example.skeleton.objectes;

import com.example.skeleton.shaders.TipusShader;

/**
 * Triangle simple, amb un color diferent a cada vertex.
 *
 * Fixa't en Rectangle per veure el patro: una subclasse d'ObjecteGrafic nomes
 * aporta les seves dades i diu amb quin shader vol pintar-se. Tota la gestio
 * de buffers la fa la classe base.
 */
public class Triangle extends ObjecteGrafic {

    // TODO (7/7): definir la geometria d'un triangle propi.
    //
    //   a) Omple VERTEXS seguint la mateixa disposicio entrellacada que
    //      Rectangle: per cada vertex, 3 floats de posicio (X, Y, Z) seguits
    //      de 3 floats de color (R, G, B).
    //
    //      Les coordenades van en NDC: el centre de la pantalla es (0, 0) i
    //      els limits visibles son -1 i 1 en els dos eixos. Col-loca'l a la
    //      meitat dreta per no trepitjar el Rectangle.
    //
    //   b) Omple INDEXS. Un triangle no comparteix cap vertex amb ningu, pero
    //      mantenim l'EBO per uniformitat amb la resta d'objectes.
    //
    //   c) Comprova que el nombre d'INDEXS que escrius es multiple de 3: estem
    //      dibuixant amb GL_TRIANGLES.
    //
    //   Si no el veus apareixer, prova a invertir l'ordre de dos indexs. Per
    //   defecte OpenGL no descarta cares segons l'orientacio, pero val la pena
    //   que sapigues que l'ordre dels vertexs defineix cap on mira la cara.

    private static final float[] VERTEXS = {
            // Posicio (X,Y,Z)       // Color (R,G,B)
    };

    private static final short[] INDEXS = {
    };

    public Triangle() {
        super(TipusShader.VERTEX_COLOR, VERTEXS, INDEXS);
    }
}
