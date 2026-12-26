package com.example.skeleton.objectes;

import android.opengl.GLES30;

import com.example.skeleton.shaders.GestorShaders;
import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.Textura;

/**
 * Quad que cobreix exactament la pantalla, per a la passada de postprocessat.
 *
 * Els vertexs ja venen en coordenades de retall (NDC), de -1 a 1: no hi ha
 * camera, ni matriu de model, ni projeccio. El vertex shader els passa tal
 * qual. Es la geometria mes simple possible, gairebe la del laboratori 1.
 *
 * El que s'hi pinta es una textura que conte la imatge de l'escena, dibuixada
 * abans a un BufferFotograma. Cada fragment del quad correspon a un pixel de
 * la pantalla, i el fragment shader decideix quin color hi va a partir de la
 * imatge: aqui es on viuen els efectes.
 *
 * Fixa't en la diferencia amb QuadUI quant a les coordenades de textura:
 *
 *   - A QuadUI la V creix cap avall, perque la textura ve d'un bitmap, i un
 *     bitmap te la primera fila a DALT.
 *
 *   - Aqui la textura l'ha escrita OpenGL, que posa la primera fila a BAIX,
 *     igual que l'eix Y de NDC. Els dos sistemes coincideixen i la V creix cap
 *     amunt. Si es copies la taula de QuadUI, l'escena sortiria capgirada.
 *
 * Disposicio dels vertexs: posicio (2 floats) + coordenada de textura (2) = 4.
 */
public class QuadPantalla extends ObjecteGrafic {

    private static final int COMPONENTS = 4;
    private static final int STRIDE_QUAD = COMPONENTS * FLOAT_SIZE; // 16 bytes

    private static final int OFFSET_POSICIO = 0;
    private static final int OFFSET_TEXTURA = 2 * FLOAT_SIZE; // 8

    private static final int UNITAT_ESCENA = 0;

    private static final float[] VERTEXS = {
            // Posicio NDC (X,Y)   // Textura (U,V)
            -1.0f, -1.0f,          0.0f, 0.0f, // 0: inferior esquerre
             1.0f, -1.0f,          1.0f, 0.0f, // 1: inferior dret
             1.0f,  1.0f,          1.0f, 1.0f, // 2: superior dret
            -1.0f,  1.0f,          0.0f, 1.0f  // 3: superior esquerre
    };

    private static final short[] INDEXS = {
            0, 1, 2,
            0, 2, 3
    };

    // La textura que es mostreja. No la posseeix: es del BufferFotograma, i
    // canvia quan la pantalla canvia de mida.
    private Textura escena;

    // Parametres de l'efecte. Els actualitza el renderitzador a cada fotograma.
    private float intensitat = 0.0f;
    private float temps = 0.0f;
    private float ampladaPantalla = 1.0f;
    private float alcadaPantalla = 1.0f;

    private int locIntensitat = -1;
    private int locTemps = -1;
    private int locResolucio = -1;

    public QuadPantalla() {
        super(TipusShader.POSTPROCESSAT, VERTEXS, INDEXS);
    }

    @Override
    public void inicialitza(GestorShaders gestor) {
        super.inicialitza(gestor);

        locIntensitat = programa.getUniformLocation("uIntensitat");
        locTemps = programa.getUniformLocation("uTemps");
        locResolucio = programa.getUniformLocation("uResolucio");

        // El sampler apunta a la unitat 0 per sempre: n'hi ha prou d'un cop.
        programa.use();
        GLES30.glUniform1i(programa.getUniformLocation("uEscena"), UNITAT_ESCENA);
    }

    /** Quina textura es mostreja: la del FBO on s'ha dibuixat l'escena. */
    public void setEscena(Textura escena) {
        this.escena = escena;
    }

    /** De 0 (imatge neta) a 1 (efecte de maxima velocitat). */
    public void setIntensitat(float intensitat) {
        this.intensitat = intensitat;
    }

    public void setTemps(float segons) {
        this.temps = segons;
    }

    public void setResolucio(int amplada, int alcada) {
        this.ampladaPantalla = amplada;
        this.alcadaPantalla = alcada;
    }

    /** Disposicio de 4 floats: posicio 2D i coordenada de textura. */
    @Override
    protected void configuraAtributs() {
        // Atribut 0: Posicio (vec2). El shader la declara vec2: no cal Z.
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, STRIDE_QUAD, OFFSET_POSICIO);
        GLES30.glEnableVertexAttribArray(0);

        // Atribut 1: Coordenada de textura (vec2)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, STRIDE_QUAD, OFFSET_TEXTURA);
        GLES30.glEnableVertexAttribArray(1);
    }

    @Override
    protected void preparaDibuix(Camera camera) {
        if (escena != null) {
            escena.activa(UNITAT_ESCENA);
        }

        GLES30.glUniform1f(locIntensitat, intensitat);
        GLES30.glUniform1f(locTemps, temps);
        GLES30.glUniform2f(locResolucio, ampladaPantalla, alcadaPantalla);
    }

    /** Dibuixa el quad. Sense camera: els vertexs ja son a NDC. */
    public void dibuixa() {
        draw(null, null);
    }
}
