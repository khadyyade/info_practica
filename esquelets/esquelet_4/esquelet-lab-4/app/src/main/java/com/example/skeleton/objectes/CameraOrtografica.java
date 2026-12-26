package com.example.skeleton.objectes;

import android.opengl.Matrix;

/**
 * Camera ortografica per a la interficie d'usuari: no hi ha perspectiva, els
 * objectes es veuen de la mateixa mida visquin on visquin.
 *
 * El sistema de coordenades que estableix es en PIXELS amb l'origen a dalt a
 * l'esquerra, que es com es raona sobre una interficie: un element situat a
 * (24, 24) amb una mida de 96x96 ocupa exactament aquests pixels, independentment
 * de l'orientacio del dispositiu.
 *
 * Aixo s'aconsegueix passant a Matrix.orthoM() el "bottom" i el "top" al reves
 * (l'alcada i 0, respectivament), cosa que inverteix l'eix Y respecte del
 * conveni d'OpenGL, on el zero es a baix.
 *
 * La matriu de vista es queda com la identitat: en una interficie no hi ha cap
 * camera que es mogui, els elements es col-loquen on toca i prou.
 */
public class CameraOrtografica extends Camera {

    // En 2D nomes cal un marge minim de profunditat per poder ordenar elements
    // que se superposen.
    private static final float PLA_PROPER = -1.0f;
    private static final float PLA_LLUNYA = 1.0f;

    private static final float[] ORIGEN = {0.0f, 0.0f, 0.0f};

    private int amplada;
    private int alcada;

    @Override
    public void actualitzaProjeccio(int amplada, int alcada) {
        if (amplada == 0 || alcada == 0) {
            return;
        }

        this.amplada = amplada;
        this.alcada = alcada;

        // Parametres: left, right, bottom, top, near, far.
        // bottom = alcada i top = 0 es el que posa l'origen a dalt a l'esquerra.
        Matrix.orthoM(matriuProjeccio, 0, 0.0f, amplada, alcada, 0.0f, PLA_PROPER, PLA_LLUNYA);

        combina();
    }

    /** Amplada de la superficie en pixels, util per ancorar elements a la dreta. */
    public int getAmplada() {
        return amplada;
    }

    /** Alcada de la superficie en pixels, util per ancorar elements a baix. */
    public int getAlcada() {
        return alcada;
    }

    @Override
    public float[] getPosicioMon() {
        // Una camera ortografica d'interficie no te posicio significativa.
        return ORIGEN;
    }

    @Override
    public float[] getMatriuVistaProjeccioSenseTranslacio() {
        // La vista d'aquesta camera ja es la identitat: no hi ha translacio que
        // eliminar i les dues matrius son la mateixa.
        return getMatriuVistaProjeccio();
    }
}
