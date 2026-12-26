package com.example.skeleton.objectes;

import android.content.res.AssetManager;
import android.opengl.GLES30;

import com.example.skeleton.shaders.TipusShader;
import com.example.skeleton.textures.Material;

/**
 * Model carregat d'un fitxer Wavefront OBJ i pintat amb un material.
 *
 * Disposicio dels vertexs, 11 floats:
 *     posicio (3) + coordenada de textura (2) + normal (3) + tangent (3)
 *
 * Es el que produeix CarregadorObj. La tangent no ve del fitxer: el carregador
 * la calcula a partir de les derivades de les coordenades de textura, i es el
 * que permet interpretar un mapa de normals.
 *
 * El model es carrega normalitzat: centrat a l'origen i amb la dimensio mes
 * gran valent 1. Per col-locar-lo, girar-lo o fer-lo mes gran s'usen els
 * setPosicio(), setRotacio() i setEscala() de la classe base. Les coordenades
 * del VBO no es toquen mai.
 */
public class ObjecteObj extends ObjecteTexturat {

    private static final int COMPONENTS_OBJ = CarregadorObj.FLOATS_PER_VERTEX; // 11
    private static final int STRIDE_OBJ = COMPONENTS_OBJ * FLOAT_SIZE;         // 44 bytes

    private static final int OFFSET_POSICIO = CarregadorObj.OFFSET_POSICIO * FLOAT_SIZE; // 0
    private static final int OFFSET_TEXTURA = CarregadorObj.OFFSET_TEXTURA * FLOAT_SIZE; // 12
    private static final int OFFSET_NORMAL = CarregadorObj.OFFSET_NORMAL * FLOAT_SIZE;   // 20
    private static final int OFFSET_TANGENT = CarregadorObj.OFFSET_TANGENT * FLOAT_SIZE; // 32

    /**
     * Carrega el model amb el shader de material complet, que admet mapa de
     * normals i reflexio d'entorn.
     */
    public ObjecteObj(AssetManager assets, String rutaObj, Material material) {
        this(assets, rutaObj, material, CarregadorObj.ModeUV.FITXER, TipusShader.MATERIAL);
    }

    /** Igual que l'anterior, triant d'on surten les coordenades de textura. */
    public ObjecteObj(AssetManager assets, String rutaObj, Material material,
                      CarregadorObj.ModeUV modeUV) {
        this(assets, rutaObj, material, modeUV, TipusShader.MATERIAL);
    }

    /**
     * Versio completa: permet triar tambe el shader, per exemple
     * TipusShader.TEXTURA_LLUM per al model il-luminat pero sense mapa de
     * normals ni entorn, o TipusShader.TEXTURA per deixar-lo pla.
     */
    public ObjecteObj(AssetManager assets, String rutaObj, Material material,
                      CarregadorObj.ModeUV modeUV, TipusShader tipusShader) {
        this(CarregadorObj.carrega(assets, rutaObj, modeUV), assets, material, tipusShader);
    }

    /**
     * Constructor privat: necessari perque la crida a super() ha de ser la
     * primera instruccio, i per tant el model s'ha d'haver carregat abans.
     */
    private ObjecteObj(CarregadorObj.DadesMalla malla, AssetManager assets,
                       Material material, TipusShader tipusShader) {
        super(tipusShader, malla.vertices, malla.indices, assets, material);
    }

    /**
     * Disposicio d'11 floats. Les "location" coincideixen amb els
     * layout(location = N) dels shaders.
     *
     * L'atribut 3 (la tangent) nomes el consumeix el shader de material. Als
     * altres els sobra, i configurar un atribut que el programa no fa servir es
     * perfectament legal: simplement no es llegeix.
     */
    @Override
    protected void configuraAtributs() {

        // TODO (12/14): descriure la disposicio d'11 floats per vertex.
        //
        //   Quatre atributs ara, no tres:
        //     location 0: posicio, 3 floats
        //     location 1: coordenada de textura, 2 floats
        //     location 2: normal, 3 floats
        //     location 3: tangent, 3 floats
        //
        //   Les constants de dalt ja tenen el stride i els offsets calculats.
        //   Comprova que entens d'on surten els numeros: el stride son 44 bytes
        //   i no 32 com a la practica anterior, i tots els offsets a partir del
        //   segon atribut han canviat perque la tangent s'ha afegit al final.
        //
        //   PERO ATENCIO A UNA COSA IMPORTANT: aquest stride de 44 afecta TOTS
        //   els shaders que facin servir aquest objecte, no nomes el de
        //   material. El SpiderBot es dibuixa amb textura_llum, que nomes
        //   declara els atributs 0, 1 i 2. Funciona igualment: configurar un
        //   atribut que el programa no consumeix es perfectament legal i
        //   simplement no es llegeix.
        //
        //   El que NO funcionaria es deixar el stride antic de 32 pensant que
        //   als shaders vells els va bé: llegirien els vertexs desalineats i el
        //   model sortiria irreconeixible.

        throw new UnsupportedOperationException("TODO (12/14): ObjecteObj.configuraAtributs()");
    }
}
