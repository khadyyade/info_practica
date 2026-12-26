package com.example.skeleton.textures;

import android.opengl.GLES30;
import android.util.Log;

/**
 * Base de qualsevol textura de GPU.
 *
 * El que canvia entre una textura 2D i un cubemap no es gairebe res del cicle
 * de vida: totes dues es generen amb glGenTextures(), s'enllacen, es
 * configuren i s'esborren igual. L'unica diferencia es l'OBJECTIU al qual
 * s'enllacen, GL_TEXTURE_2D o GL_TEXTURE_CUBE_MAP, i com s'hi pugen les dades.
 *
 * Per aixo l'objectiu es un metode abstracte: amb aixo, activa() i allibera()
 * valen per a les dues sense cap condicional.
 *
 * Les subclasses fan crides a OpenGL al constructor, de manera que NOMES es
 * poden construir des del fil de render (GLThread) amb el context EGL creat.
 */
public abstract class Textura {

    protected static final String TAG = "Textura";

    protected final int[] idTextura = new int[1];

    protected Textura() {
        GLES30.glGenTextures(1, idTextura, 0);

        if (idTextura[0] == 0) {
            throw new RuntimeException("Error creant la textura.");
        }
    }

    /** GL_TEXTURE_2D o GL_TEXTURE_CUBE_MAP. */
    protected abstract int getObjectiu();

    /**
     * Enllaca aquesta textura a una unitat de mostreig.
     *
     * Les unitats son ranures numerades: hi pots tenir diverses textures
     * actives alhora i cada sampler del shader apunta a una. Amb un material de
     * color, normals i entorn se'n fan servir tres.
     *
     * @param unitat Numero d'unitat (0, 1, 2...), no la constant GL_TEXTURE0.
     */
    public void activa(int unitat) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unitat);
        GLES30.glBindTexture(getObjectiu(), idTextura[0]);
    }

    /** Allibera la textura de la GPU. Cal cridar-la des del fil GL. */
    public void allibera() {
        if (idTextura[0] != 0) {
            GLES30.glDeleteTextures(1, idTextura, 0);
            idTextura[0] = 0;
        }
    }

    public int getId() {
        return idTextura[0];
    }

    protected void enllaca() {
        GLES30.glBindTexture(getObjectiu(), idTextura[0]);
    }

    protected void desenllaca() {
        GLES30.glBindTexture(getObjectiu(), 0);
    }

    protected static void registra(String missatge) {
        Log.i(TAG, missatge);
    }
}
