package com.example.skeleton.llums;

import android.opengl.GLES30;

import com.example.skeleton.shaders.ProgramaShader;

import java.util.ArrayList;
import java.util.List;

/**
 * Conjunt de llums de l'escena i responsable d'enviar-les als shaders.
 *
 * Segueix el mateix criteri que la camera: es un objecte de l'escena que es
 * propaga cap avall a draw(), en lloc de guardar-se'n una copia a cada objecte
 * que es pugui desincronitzar.
 *
 * El nombre maxim de llums puntuals esta fixat perque un shader GLSL no pot
 * declarar arrays de mida variable: la mida ha de ser una constant de
 * compilacio. Si en canvies el valor aqui, canvia'l tambe a textura_llum.fra.
 */
public class Illuminacio {

    /** Ha de coincidir amb MAX_LLUMS_PUNTUALS de textura_llum.fra. */
    public static final int MAX_LLUMS_PUNTUALS = 4;

    // Llum ambient: una aproximacio barata de la llum que rebota per l'escena.
    // Sense ella, les cares que no miren cap a cap llum queden absolutament
    // negres, cosa que a la realitat no passa gairebe mai.
    private final float[] ambient = {0.12f, 0.12f, 0.16f};

    private LlumDireccional llumDireccional;
    private final List<LlumPuntual> llumsPuntuals = new ArrayList<>();

    public Illuminacio setAmbient(float r, float g, float b) {
        ambient[0] = r;
        ambient[1] = g;
        ambient[2] = b;
        return this;
    }

    public Illuminacio setLlumDireccional(LlumDireccional llum) {
        this.llumDireccional = llum;
        return this;
    }

    /**
     * Afegeix una llum puntual. Les que passin de MAX_LLUMS_PUNTUALS
     * s'ignoren amb una excepcio, en lloc de desapareixer en silenci.
     */
    public Illuminacio afegeixLlumPuntual(LlumPuntual llum) {
        if (llumsPuntuals.size() >= MAX_LLUMS_PUNTUALS) {
            throw new IllegalStateException("Nomes es poden tenir "
                    + MAX_LLUMS_PUNTUALS + " llums puntuals. Augmenta la constant"
                    + " aqui i a textura_llum.fra si en necessites mes.");
        }

        llumsPuntuals.add(llum);
        return this;
    }

    /**
     * Envia totes les llums als uniforms del programa indicat.
     *
     * Els shaders que no declaren aquests uniforms (el de color per vertex, el
     * de la interficie) reben localitzacions -1 i les crides s'ignoren soles.
     * Per aixo aquest metode es pot cridar sempre, sense comprovar amb quin
     * shader s'esta pintant.
     *
     * @param posicioCamera On es l'observador, necessari per al component
     *                      especular: un reflex brillant depen d'on es mira.
     */
    public void aplica(ProgramaShader programa, float[] posicioCamera) {
        GLES30.glUniform3f(programa.getUniformLocation("uLlumAmbient"),
                ambient[0], ambient[1], ambient[2]);

        GLES30.glUniform3f(programa.getUniformLocation("uPosicioCamera"),
                posicioCamera[0], posicioCamera[1], posicioCamera[2]);

        aplicaDireccional(programa);
        aplicaPuntuals(programa);
    }

    private void aplicaDireccional(ProgramaShader programa) {
        if (llumDireccional == null) {
            // Intensitat zero equival a no tenir-ne: evitem una branca al shader.
            GLES30.glUniform1f(programa.getUniformLocation("uIntensitatDireccional"), 0.0f);
            return;
        }

        float[] direccio = llumDireccional.getDireccio();
        float[] color = llumDireccional.getColor();

        GLES30.glUniform3f(programa.getUniformLocation("uDireccioDireccional"),
                direccio[0], direccio[1], direccio[2]);
        GLES30.glUniform3f(programa.getUniformLocation("uColorDireccional"),
                color[0], color[1], color[2]);
        GLES30.glUniform1f(programa.getUniformLocation("uIntensitatDireccional"),
                llumDireccional.getIntensitat());
    }

    private void aplicaPuntuals(ProgramaShader programa) {
        GLES30.glUniform1i(programa.getUniformLocation("uNombreLlumsPuntuals"),
                llumsPuntuals.size());

        for (int i = 0; i < llumsPuntuals.size(); i++) {
            LlumPuntual llum = llumsPuntuals.get(i);

            // Els camps d'un array d'structs s'adrecen pel nom complet, element
            // a element: "uLlumsPuntuals[0].posicio". No hi ha cap manera
            // d'enviar l'struct sencer d'un sol cop.
            String prefix = "uLlumsPuntuals[" + i + "].";

            float[] posicio = llum.getPosicio();
            float[] color = llum.getColor();

            GLES30.glUniform3f(programa.getUniformLocation(prefix + "posicio"),
                    posicio[0], posicio[1], posicio[2]);
            GLES30.glUniform3f(programa.getUniformLocation(prefix + "color"),
                    color[0], color[1], color[2]);
            GLES30.glUniform1f(programa.getUniformLocation(prefix + "intensitat"),
                    llum.getIntensitat());
            GLES30.glUniform1f(programa.getUniformLocation(prefix + "atenuacioLineal"),
                    llum.getAtenuacioLineal());
            GLES30.glUniform1f(programa.getUniformLocation(prefix + "atenuacioQuadratica"),
                    llum.getAtenuacioQuadratica());
        }
    }

    public List<LlumPuntual> getLlumsPuntuals() {
        return llumsPuntuals;
    }

    public LlumDireccional getLlumDireccional() {
        return llumDireccional;
    }
}
