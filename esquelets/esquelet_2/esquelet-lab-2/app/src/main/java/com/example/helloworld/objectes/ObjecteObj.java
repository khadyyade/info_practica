package com.example.helloworld.objectes;

import android.content.res.AssetManager;
import android.opengl.GLES30;

import com.example.helloworld.shaders.GestorShaders;
import com.example.helloworld.shaders.TipusShader;
import com.example.helloworld.textures.Textura;

/**
 * Model carregat d'un fitxer Wavefront OBJ i pintat amb una textura.
 *
 * Aquesta classe nomes ajunta les peces que ja tens: el carregador li dona la
 * geometria, la classe Textura la imatge, i la classe base els buffers i la
 * matriu de model.
 *
 * Disposicio dels vertexs, DIFERENT de la de la classe base:
 *     posicio (3 floats) + coordenada de textura (2) + normal (3) = 8 floats
 *
 * El model es carrega normalitzat: centrat a l'origen i amb la dimensio mes
 * gran valent 1. Per col-locar-lo, girar-lo o fer-lo mes gran s'usen els
 * setPosicio(), setRotacio() i setEscala() de la classe base. Les coordenades
 * del VBO no es toquen mai.
 */
public class ObjecteObj extends ObjecteGrafic {

    // Unitat de mostreig on s'enllaca la textura. Amb una sola textura, la 0.
    private static final int UNITAT_TEXTURA = 0;

    private final AssetManager assets;
    private final String rutaTextura;

    private Textura textura;

    /**
     * Carrega el model fent servir les coordenades de textura del fitxer.
     *
     * @param assets      AssetManager, obtingut amb context.getAssets().
     * @param rutaObj     Ruta del model dins d'assets (ex. "models/cub.obj").
     * @param rutaTextura Ruta de la imatge dins d'assets (ex. "textures/escacs.png").
     */
    public ObjecteObj(AssetManager assets, String rutaObj, String rutaTextura) {
        this(CarregadorObj.carrega(assets, rutaObj), assets, rutaTextura);
    }

    /**
     * Igual que l'anterior, triant d'on surten les coordenades de textura.
     * Necessari per als models que no porten mapa UV utilitzable.
     */
    public ObjecteObj(AssetManager assets, String rutaObj, String rutaTextura,
                      CarregadorObj.ModeUV modeUV) {
        this(CarregadorObj.carrega(assets, rutaObj, modeUV), assets, rutaTextura);
    }

    /**
     * Constructor privat: necessari perque la crida a super() ha de ser la
     * primera instruccio, i per tant el model s'ha d'haver carregat abans.
     */
    private ObjecteObj(CarregadorObj.DadesMalla malla, AssetManager assets, String rutaTextura) {
        super(TipusShader.TEXTURA, malla.vertices, malla.indices);

        this.assets = assets;
        this.rutaTextura = rutaTextura;
    }

    @Override
    public void inicialitza(GestorShaders gestor) {
        // Crea el VAO, el VBO i l'EBO, i resol el programa shader i els uniforms.
        super.inicialitza(gestor);

        // TODO (11/11a): carregar la textura i dir-li al sampler quina unitat
        //                ha de mostrejar.
        //
        //   a) Construeix la Textura amb "assets" i "rutaTextura" i guarda-la
        //      al camp "textura". Fixa't que aixo es fa AQUI i no al
        //      constructor: nomes en aquest punt estem al fil GL amb el context
        //      EGL creat. Al constructor peteria.
        //
        //   b) Assigna el uniform "uTextura" amb glUniform1i(). El valor que se
        //      li dona es el NUMERO D'UNITAT (tens UNITAT_TEXTURA), no
        //      l'identificador de la textura ni la constant GL_TEXTURE0. Es una
        //      confusio molt facil de fer i no dona cap error: simplement no es
        //      veu la textura.
        //
        //   c) Recorda que per assignar un uniform el programa ha d'estar
        //      ACTIU. Tens programa.use() i programa.getUniformLocation().
        //
        //   d) Per que nomes es fa un cop, aqui, i no a cada fotograma? Perque
        //      la unitat no canvia mai. El que si cal repetir cada fotograma es
        //      l'ENLLAC de la textura, i aixo va a preparaDibuix().

        throw new UnsupportedOperationException("TODO (11/11a): ObjecteObj.inicialitza()");
    }

    /**
     * Disposicio de 8 floats: posicio, coordenada de textura i normal.
     */
    @Override
    protected void configuraAtributs() {

        // TODO (11/11b): descriure la disposicio de 8 floats per vertex.
        //
        //   Es el mateix exercici que el configuraAtributs() de la practica
        //   anterior, pero amb TRES atributs en lloc de dos i mides diferents.
        //   Torna a calcular el stride i els offsets en BYTES; no reaprofitis
        //   els numeros de l'altra disposicio.
        //
        //   Els atributs, amb les "location" que declara textura.ver:
        //     - location 0: posicio, 3 floats
        //     - location 1: coordenada de textura, 2 floats  <- compte, 2, no 3
        //     - location 2: normal, 3 floats
        //
        //   Per a cada un, glVertexAttribPointer() i glEnableVertexAttribArray().
        //
        //   L'atribut 2 encara no el fa servir cap shader. Configura'l igual:
        //   ja esta al VBO i el dia que afegeixis il-luminacio no hauras de
        //   tocar res. Configurar un atribut que el programa no consumeix es
        //   perfectament legal i no dona cap error.
        //
        //   Si el model surt reconeixible pero amb la textura mal repartida,
        //   l'error es aqui i no al carregador.

        throw new UnsupportedOperationException("TODO (11/11b): ObjecteObj.configuraAtributs()");
    }

    /**
     * S'executa a cada fotograma, amb el programa ja actiu i abans de dibuixar.
     */
    @Override
    protected void preparaDibuix() {

        // TODO (11/11c): enllacar la textura a la seva unitat.
        //
        //   Es una sola linia, amb el metode activa() de la classe Textura.
        //
        //   Per que a cada fotograma i no un sol cop a inicialitza()? Perque
        //   l'enllac de textura es estat GLOBAL, no forma part del VAO. Si un
        //   altre objecte enllaca una textura diferent a la mateixa unitat, la
        //   teva deixa d'estar-hi. Amb un sol objecte texturat no ho notaries;
        //   amb dos, el segon es pintaria amb la textura del primer.

        throw new UnsupportedOperationException("TODO (11/11c): ObjecteObj.preparaDibuix()");
    }

    @Override
    public void allibera() {
        if (textura != null) {
            textura.allibera();
            textura = null;
        }
        super.allibera();
    }
}
