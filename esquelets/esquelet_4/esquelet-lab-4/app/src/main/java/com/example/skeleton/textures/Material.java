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

        // TODO (6/14a): dir a cada sampler de quina unitat ha de mostrejar.
        //
        //   Son quatre crides a glUniform1i(), una per sampler:
        //     uMapaColor   -> UNITAT_COLOR
        //     uMapaNormals -> UNITAT_NORMALS
        //     uMapaEntorn  -> UNITAT_ENTORN
        //     uTextura     -> UNITAT_COLOR
        //
        //   La quarta es el nom que fan servir els shaders antics (la
        //   interficie i el model il-luminat sense material complet). Apunta a
        //   la mateixa unitat que uMapaColor: aixi els dos jocs de shaders
        //   conviuen sense haver de distingir-los des del Java.
        //
        //   Els que no existeixin en el shader actual donaran -1 i la crida
        //   s'ignorara sola. Es exactament el mateix mecanisme que ja fas
        //   servir amb les matrius i les llums.

        throw new UnsupportedOperationException("TODO (6/14a): assignaUnitats()");
    }

    /**
     * Enllaca les textures i envia els parametres. Es crida a cada fotograma,
     * amb el programa ja actiu.
     */
    public void aplica(ProgramaShader programa) {

        // TODO (6/14b): enllacar les textures i enviar els parametres.
        //
        //   a) Enllaca cada mapa a la seva unitat amb activa(). El de color hi
        //      es sempre; els altres dos son opcionals i poden ser null.
        //
        //   b) Envia uTeMapaNormals com a ENTER: 1 si n'hi ha, 0 si no.
        //
        //      Per que un enter i no un booleà? Perque GLSL ES no te una manera
        //      portable d'omplir un uniform de tipus bool, i glUniform1i es
        //      l'opcio que funciona arreu.
        //
        //      I per que una branca al shader en comptes d'esquivar-la? Perque
        //      una branca sobre un UNIFORM es barata: tots els fragments del
        //      grup prenen el mateix cami i no hi ha divergencia. La que surt
        //      cara es la que depen d'un valor que canvia per pixel, perque
        //      aleshores el maquinari executa els dos camins i descarta.
        //
        //   c) Envia uBrillantor i uReflectivitat com a floats. Si no hi ha
        //      mapa d'entorn, envia reflectivitat ZERO independentment del
        //      valor configurat: si no, el shader intentaria mostrejar un
        //      samplerCube que no te res enllacat i el resultat es indefinit
        //      (segons el driver, negre, soroll o el contingut d'una altra
        //      textura).
        //
        //   PER QUE AIXO VA AQUI I LES UNITATS A assignaUnitats()?
        //
        //   Perque son coses de naturalesa diferent. La correspondencia entre
        //   sampler i unitat no canvia MAI: es pot assignar un sol cop a la
        //   inicialitzacio. L'ENLLAC de la textura, en canvi, es estat GLOBAL i
        //   no forma part del VAO: si un altre objecte enllaca una altra
        //   textura a la mateixa unitat, la teva deixa d'estar-hi. Per aixo cal
        //   repetir-ho a cada fotograma.

        throw new UnsupportedOperationException("TODO (6/14b): aplica()");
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
