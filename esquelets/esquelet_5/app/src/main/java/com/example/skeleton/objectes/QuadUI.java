package com.example.skeleton.objectes;

import android.content.res.AssetManager;
import android.opengl.GLES30;

import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.Material;

/**
 * Element pla d'interficie: un rectangle texturat que es dibuixa amb la camera
 * ortografica, en coordenades de PIXELS.
 *
 * La geometria es un quadrat unitat de (0,0) a (1,1). La posicio i la mida
 * reals surten de la matriu de model: setPosicio() indica la cantonada superior
 * esquerra en pixels i setEscala() l'amplada i l'alcada, tambe en pixels. Un
 * element a (24, 24) amb escala (96, 96, 1) ocupa exactament aquests pixels.
 *
 * Reaprofitar el mateix quad unitat per a tots els elements es el que permet
 * que canviar de mida no costi res: no es torna a tocar cap buffer, nomes
 * canvia una matriu.
 *
 * Disposicio dels vertexs: posicio (3 floats) + coordenada de textura (2) = 5.
 * No hi ha normal: un element d'interficie no s'il-lumina.
 */
public class QuadUI extends ObjecteTexturat {

    private static final int COMPONENTS_UI = 5;
    private static final int STRIDE_UI = COMPONENTS_UI * FLOAT_SIZE; // 20 bytes

    private static final int OFFSET_POSICIO = 0;
    private static final int OFFSET_TEXTURA = 3 * FLOAT_SIZE; // 12

    /**
     * Quadrat unitat. La coordenada de textura coincideix amb la posicio
     * perque la camera d'interficie ja te l'origen a dalt a l'esquerra, igual
     * que la primera fila d'un bitmap: amb els dos sistemes orientats igual,
     * no cal invertir res.
     */
    private static final float[] VERTEXS = {
            // Posicio (X,Y,Z)     // Textura (U,V)
            0.0f, 0.0f, 0.0f,      0.0f, 0.0f, // 0: superior esquerre
            1.0f, 0.0f, 0.0f,      1.0f, 0.0f, // 1: superior dret
            1.0f, 1.0f, 0.0f,      1.0f, 1.0f, // 2: inferior dret
            0.0f, 1.0f, 0.0f,      0.0f, 1.0f  // 3: inferior esquerre
    };

    private static final short[] INDEXS = {
            0, 1, 2,
            0, 2, 3
    };

    // Color multiplicador. Serveix per tenyir l'element o per fer-lo
    // semitransparent sense tocar la textura.
    private final float[] tint = {1.0f, 1.0f, 1.0f, 1.0f};

    // Animacio de resplendor: el rellotge i la forca del batec.
    private float temps = 0.0f;
    private float resplendor = 0.0f;

    public QuadUI(AssetManager assets, String rutaTextura) {
        super(TipusShader.UI, VERTEXS, INDEXS, assets, new Material(rutaTextura));
    }

    /** Segons des de l'arrencada, per a les animacions del shader. */
    public QuadUI setTemps(float segons) {
        this.temps = segons;
        return this;
    }

    /** Forca del batec de resplendor, de 0 (apagat) a 1. */
    public QuadUI setResplendor(float resplendor) {
        this.resplendor = resplendor;
        return this;
    }

    /** Color i opacitat amb que es multiplica la textura. */
    public QuadUI setTint(float r, float g, float b, float a) {
        tint[0] = r;
        tint[1] = g;
        tint[2] = b;
        tint[3] = a;
        return this;
    }

    /**
     * Diu si un punt de la pantalla, en pixels, cau dins de l'element.
     *
     * Els gestos arriben en pixels amb l'origen a dalt a l'esquerra, i els
     * elements s'hi col-loquen en el mateix sistema: n'hi ha prou amb comparar
     * rectangles, sense desfer cap projeccio.
     */
    public boolean conte(float x, float y) {
        float[] p = getPosicio();
        float[] mida = getEscala();
        return x >= p[0] && x <= p[0] + mida[0]
                && y >= p[1] && y <= p[1] + mida[1];
    }

    /** Situa l'element i li dona mida, tot en pixels. */
    public QuadUI situa(float x, float y, float amplada, float alcada) {
        setPosicio(x, y, 0.0f);
        setEscala(amplada, alcada, 1.0f);
        return this;
    }

    /**
     * Disposicio de 5 floats: posicio i coordenada de textura, sense normal.
     */
    @Override
    protected void configuraAtributs() {
        // Atribut 0: Posicio (vec3)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, STRIDE_UI, OFFSET_POSICIO);
        GLES30.glEnableVertexAttribArray(0);

        // Atribut 1: Coordenada de textura (vec2)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, STRIDE_UI, OFFSET_TEXTURA);
        GLES30.glEnableVertexAttribArray(1);
    }

    @Override
    protected void preparaDibuix(Camera camera) {
        super.preparaDibuix(camera);

        GLES30.glUniform4f(programa.getUniformLocation("uTint"),
                tint[0], tint[1], tint[2], tint[3]);

        GLES30.glUniform1f(programa.getUniformLocation("uTemps"), temps);
        GLES30.glUniform1f(programa.getUniformLocation("uResplendor"), resplendor);
    }
}
