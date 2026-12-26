package com.example.skeleton.textures;

import android.content.res.AssetManager;
import android.opengl.GLES30;

import com.example.skeleton.shaders.ProgramaShader;

/**
 * Propietats de superficie d'un objecte: els seus mapes i els seus parametres.
 *
 * Fa amb les textures el que Illuminacio fa amb les llums: les posseeix i les
 * envia als uniforms. Abans aquesta feina estava repartida entre ObjecteTexturat
 * (que nomes sabia de UNA textura) i la seva subclasse, cosa que deixava de
 * funcionar en el moment que un objecte en necessita tres.
 *
 * Reparticio de les unitats de mostreig, que ha de coincidir amb els samplers
 * del shader:
 *
 *     unitat 0 -> mapa de color (sempre hi es)
 *     unitat 1 -> mapa de normals (opcional)
 *     unitat 2 -> mapa d'entorn, un cubemap (opcional)
 *
 * El mapa d'entorn es una REFERENCIA a un cubemap de fora, no una copia: tota
 * l'escena reflecteix el mateix cel i no te cap sentit carregar-lo per
 * material. Per aixo el Material no l'allibera.
 *
 * CICLE DE VIDA: el constructor nomes guarda rutes, sense tocar OpenGL, igual
 * que els objectes grafics. Les textures es creen a carrega(), que s'ha de
 * cridar des del fil GL.
 */
public class Material {

    public static final int UNITAT_COLOR = 0;
    public static final int UNITAT_NORMALS = 1;
    public static final int UNITAT_ENTORN = 2;

    private final String rutaColor;
    private String rutaNormals;

    private Textura2D mapaColor;
    private Textura2D mapaNormals;
    private TexturaCubemap mapaEntorn;

    // Exponent especular: com de concentrat es el reflex brillant. Valors alts
    // donen un punt petit i dur (metall polit); valors baixos, un reflex ampli
    // i difus (plastic mat).
    private float brillantor = 32.0f;

    // Quanta llum del cubemap es suma al color final. A 0 no es reflecteix res.
    private float reflectivitat = 0.0f;

    public Material(String rutaColor) {
        this.rutaColor = rutaColor;
    }

    /** Mapa de normals en espai tangent. Si no se'n posa, s'usa la normal geometrica. */
    public Material setMapaNormals(String ruta) {
        this.rutaNormals = ruta;
        return this;
    }

    /**
     * Cubemap d'entorn que aquest material reflecteix. S'hi passa ja carregat
     * perque es compartit per tota l'escena.
     */
    public Material setMapaEntorn(TexturaCubemap cubemap) {
        this.mapaEntorn = cubemap;
        return this;
    }

    public Material setBrillantor(float brillantor) {
        this.brillantor = brillantor;
        return this;
    }

    public Material setReflectivitat(float reflectivitat) {
        this.reflectivitat = reflectivitat;
        return this;
    }

    /** Crea les textures propies. Cal cridar-la des del fil GL. */
    public void carrega(AssetManager assets) {
        mapaColor = new Textura2D(assets, rutaColor);

        if (rutaNormals != null) {
            mapaNormals = new Textura2D(assets, rutaNormals);
        }
    }

    /**
     * Assigna a cada sampler la seva unitat.
     *
     * Es fa un sol cop, a la inicialitzacio, perque la correspondencia entre
     * sampler i unitat no canvia mai. El que si cal repetir a cada fotograma es
     * l'ENLLAC de les textures, que es estat global.
     *
     * Requereix que el programa estigui actiu.
     */
    public void assignaUnitats(ProgramaShader programa) {
        GLES30.glUniform1i(programa.getUniformLocation("uMapaColor"), UNITAT_COLOR);
        GLES30.glUniform1i(programa.getUniformLocation("uMapaNormals"), UNITAT_NORMALS);
        GLES30.glUniform1i(programa.getUniformLocation("uMapaEntorn"), UNITAT_ENTORN);

        // Nom antic, pels shaders que encara el fan servir (interficie, model
        // texturat sense material complet). Apunta a la mateixa unitat.
        GLES30.glUniform1i(programa.getUniformLocation("uTextura"), UNITAT_COLOR);
    }

    /**
     * Enllaca les textures i envia els parametres. Es crida a cada fotograma,
     * amb el programa ja actiu.
     */
    public void aplica(ProgramaShader programa) {
        mapaColor.activa(UNITAT_COLOR);

        if (mapaNormals != null) {
            mapaNormals.activa(UNITAT_NORMALS);
        }

        if (mapaEntorn != null) {
            mapaEntorn.activa(UNITAT_ENTORN);
        }

        // Els shaders han de saber quins mapes existeixen de debo. S'envia com
        // a enter perque GLSL ES no te un uniform de tipus bool que es pugui
        // omplir amb glUniform1i de manera portable.
        //
        // Una branca sobre un uniform es barata: tots els fragments del grup
        // prenen el mateix cami, de manera que no hi ha divergencia. El que
        // seria car es una branca sobre un valor que canvii per pixel.
        GLES30.glUniform1i(programa.getUniformLocation("uTeMapaNormals"),
                mapaNormals != null ? 1 : 0);

        GLES30.glUniform1f(programa.getUniformLocation("uBrillantor"), brillantor);
        GLES30.glUniform1f(programa.getUniformLocation("uReflectivitat"),
                mapaEntorn != null ? reflectivitat : 0.0f);
    }

    /**
     * Allibera les textures PROPIES. El cubemap d'entorn no es toca: es
     * compartit i el posseeix qui l'ha creat.
     */
    public void allibera() {
        if (mapaColor != null) {
            mapaColor.allibera();
            mapaColor = null;
        }

        if (mapaNormals != null) {
            mapaNormals.allibera();
            mapaNormals = null;
        }

        mapaEntorn = null;
    }

    public boolean teMapaNormals() {
        return rutaNormals != null;
    }

    public float getBrillantor() {
        return brillantor;
    }

    public float getReflectivitat() {
        return reflectivitat;
    }
}
