package com.example.skeleton.objectes;

import android.opengl.GLES30;

import com.example.skeleton.corba.CorbaCatmullRom;
import com.example.skeleton.shaders.TipusShader;

/**
 * El circuit dibuixat com una linia tancada, per veure la corba.
 *
 * Cada tram (de punt de control a punt de control) va d'un color diferent,
 * alternant cian i magenta. Aixi es veu on son els punts de control, que es on
 * la segona derivada de Catmull-Rom fa salts: si el vehicle es sacseja, es pot
 * comprovar si ho fa just en un canvi de color.
 *
 * Fa servir el shader de color per vertex del laboratori 1, amb la disposicio
 * per defecte de 6 floats (posicio + color): no cal configurar res.
 */
public class LiniaCorba extends ObjecteGrafic {

    private static final int MOSTRES_PER_TRAM = 12;

    /**
     * La linia es dibuixa una mica per sota de la corba perque no travessi el
     * vehicle, que hi te el centre.
     */
    private static final float DESPLACAMENT_Y = -0.12f;

    private static final float[] COLOR_A = {0.2f, 0.9f, 1.0f};
    private static final float[] COLOR_B = {1.0f, 0.25f, 0.8f};

    public LiniaCorba(CorbaCatmullRom corba) {
        super(TipusShader.VERTEX_COLOR, mostreja(corba), indexs(corba));
    }

    @Override
    protected int getPrimitiva() {
        // GL_LINE_LOOP uneix l'ultim vertex amb el primer: la corba es tancada.
        return GLES30.GL_LINE_LOOP;
    }

    private static float[] mostreja(CorbaCatmullRom corba) {
        int total = corba.getNombrePunts() * MOSTRES_PER_TRAM;
        float[] vertexs = new float[total * 6];
        float[] p = new float[3];

        for (int k = 0; k < total; k++) {
            corba.posicio((float) k / MOSTRES_PER_TRAM, p);

            float[] color = (k / MOSTRES_PER_TRAM) % 2 == 0 ? COLOR_A : COLOR_B;

            int base = k * 6;
            vertexs[base] = p[0];
            vertexs[base + 1] = p[1] + DESPLACAMENT_Y;
            vertexs[base + 2] = p[2];
            vertexs[base + 3] = color[0];
            vertexs[base + 4] = color[1];
            vertexs[base + 5] = color[2];
        }

        return vertexs;
    }

    private static int[] indexs(CorbaCatmullRom corba) {
        int[] indexs = new int[corba.getNombrePunts() * MOSTRES_PER_TRAM];
        for (int i = 0; i < indexs.length; i++) {
            indexs[i] = i;
        }
        return indexs;
    }
}
