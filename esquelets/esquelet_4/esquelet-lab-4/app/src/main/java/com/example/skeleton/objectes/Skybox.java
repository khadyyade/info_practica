package com.example.skeleton.objectes;

import android.opengl.GLES30;

import com.example.skeleton.shaders.GestorShaders;
import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.TexturaCubemap;

/**
 * Cel de fons dibuixat amb un cubemap.
 *
 * Es un cub de costat 2 centrat a l'origen que es mira des de DINS. No fa falta
 * que sigui gran: no es el cub el que dona la sensacio de llunyania, sino el
 * fet que la matriu de vista se li aplica sense translacio. Desplacant-se, el
 * cel no es mou; nomes girant.
 *
 * TRES COSES EL FAN DIFERENT DE QUALSEVOL ALTRE OBJECTE:
 *
 * 1. Fa servir una matriu propia, la vista sense translacio. Per aixo declara
 *    el seu uniform a part en lloc d'aprofitar uVistaProjeccio, que la classe
 *    base omple amb la matriu normal.
 *
 * 2. El vertex shader li forca la profunditat al pla llunya. Combinat amb
 *    GL_LEQUAL i dibuixant-lo DESPRES de l'escena, nomes omple els pixels que
 *    ningu ha escrit. El renderitzador s'encarrega de la funcio de profunditat.
 *
 * 3. No vol que s'hi escrigui profunditat, perque es infinitament llunya i no
 *    ha de tapar res. Tambe ho gestiona el renderitzador.
 *
 * El cubemap se li passa ja carregat perque es COMPARTIT: els materials de
 * l'escena el reflecteixen, i no te cap sentit tenir-ne dues copies a la GPU.
 * Per aixo el skybox tampoc no l'allibera.
 */
public class Skybox extends ObjecteGrafic {

    /** Unitat de mostreig del cubemap del cel. */
    private static final int UNITAT_CUBEMAP = 0;

    private static final int STRIDE = 3 * FLOAT_SIZE;

    /**
     * Les 8 cantonades d'un cub de costat 2.
     *
     * No hi ha coordenades de textura: un cubemap es mostreja amb una DIRECCIO,
     * i la mateixa posicio del vertex ja serveix com a tal. Es l'avantatge de
     * centrar el cub a l'origen.
     */
    private static final float[] VERTEXS = {
            -1.0f, -1.0f,  1.0f,
             1.0f, -1.0f,  1.0f,
             1.0f,  1.0f,  1.0f,
            -1.0f,  1.0f,  1.0f,
            -1.0f, -1.0f, -1.0f,
             1.0f, -1.0f, -1.0f,
             1.0f,  1.0f, -1.0f,
            -1.0f,  1.0f, -1.0f
    };

    /**
     * Les 6 cares, orientades per ser vistes des de DINS del cub.
     *
     * Amb el descartat de cares desactivat, com en aquesta escena, l'orientacio
     * no afecta el resultat. Es manté coherent perque el dia que s'activi el
     * cel no desapareixi.
     */
    private static final short[] INDEXS = {
            0, 2, 1,  0, 3, 2,   // davant  (+Z)
            1, 6, 5,  1, 2, 6,   // dreta   (+X)
            5, 7, 4,  5, 6, 7,   // darrere (-Z)
            4, 3, 0,  4, 7, 3,   // esquerra(-X)
            3, 6, 2,  3, 7, 6,   // sobre   (+Y)
            4, 1, 5,  4, 0, 1    // sota    (-Y)
    };

    private final TexturaCubemap cubemap;

    private int locVistaProjeccioCel = -1;

    public Skybox(TexturaCubemap cubemap) {
        super(TipusShader.SKYBOX, VERTEXS, INDEXS);
        this.cubemap = cubemap;
    }

    @Override
    public void inicialitza(GestorShaders gestor) {
        super.inicialitza(gestor);

        locVistaProjeccioCel = programa.getUniformLocation("uVistaProjeccioCel");

        programa.use();
        GLES30.glUniform1i(programa.getUniformLocation("uCubemap"), UNITAT_CUBEMAP);
    }

    @Override
    protected void configuraAtributs() {

        // TODO (8/14a): descriure la disposicio dels vertexs del cel.
        //
        //   Es la mes simple de totes: un sol atribut de 3 floats, la posicio.
        //   No hi ha coordenada de textura ni normal.
        //
        //   Pensa quin stride li correspon abans de mirar la constant STRIDE.

        throw new UnsupportedOperationException("TODO (8/14a): Skybox.configuraAtributs()");
    }

    @Override
    protected void preparaDibuix(Camera camera) {

        // TODO (8/14b): enviar la matriu propia i enllacar el cubemap.
        //
        //   a) Envia la matriu del cel amb glUniformMatrix4fv() a la
        //      localitzacio locVistaProjeccioCel, que ja s'ha resolt a
        //      inicialitza(). La matriu la treus de
        //      camera.getMatriuVistaProjeccioSenseTranslacio().
        //
        //      Transpose a false, com sempre.
        //
        //   b) Enllaca el cubemap a UNITAT_CUBEMAP amb el seu metode activa().
        //
        //   PER QUE AQUEST OBJECTE REP LA CAMERA I ELS ALTRES NO LA
        //   NECESSITAVEN?
        //
        //   Perque es l'unic que fa servir una matriu DIFERENT de la que la
        //   classe base envia a tothom. ObjecteGrafic.draw() omple
        //   uVistaProjeccio amb la matriu normal, i el cel necessita la variant
        //   sense translacio. D'aqui que preparaDibuix() rebi la camera: es el
        //   punt d'extensio on una subclasse pot afegir el que nomes ella sap.

        throw new UnsupportedOperationException("TODO (8/14b): Skybox.preparaDibuix()");
    }
}
