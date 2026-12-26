package com.example.skeleton.textures;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.opengl.GLES30;
import android.opengl.GLUtils;

/**
 * Textura de cubemap: sis imatges que formen les cares d'un cub.
 *
 * A diferencia d'una textura 2D, no es mostreja amb una coordenada (u, v) sino
 * amb una DIRECCIO de tres components. OpenGL mira quina component te el valor
 * absolut mes gran per decidir quina cara toca, i amb les altres dues en
 * calcula la posicio dins d'aquella cara.
 *
 * Aixo es el que la fa util per a un cel: la direccio de mirada ja es
 * exactament el que li has de passar.
 *
 * DUES DIFERENCIES IMPORTANTS RESPECTE DE LES TEXTURES 2D:
 *
 * 1. NO s'ha d'invertir la coordenada V. A les textures 2D ho fem perque el
 *    conveni dels fitxers OBJ i el de GLUtils.texImage2D() estan al reves l'un
 *    de l'altre. Els cubemaps tenen el seu propi conveni d'orientacio per cara
 *    i els conjunts d'imatges de cel es publiquen ja preparats per a aquest
 *    conveni: invertir-les hi deixaria cada cara emmirallada i les costures no
 *    encaixarien.
 *
 * 2. L'embolcall ha de ser GL_CLAMP_TO_EDGE i no GL_REPEAT. Amb REPEAT, el
 *    filtratge de les vores de cada cara agafaria texels del costat oposat de
 *    la mateixa imatge i es veuria una linia a cada aresta del cub.
 */
public class TexturaCubemap extends Textura {

    /**
     * Les sis cares, EN AQUEST ORDRE, que es el de les constants
     * GL_TEXTURE_CUBE_MAP_POSITIVE_X i seguents.
     *
     * Qualsevol llista de noms de fitxer que es passi al constructor ha de
     * seguir aquest mateix ordre: +X, -X, +Y, -Y, +Z, -Z.
     */
    private static final int[] OBJECTIUS_CARES = {
            GLES30.GL_TEXTURE_CUBE_MAP_POSITIVE_X,
            GLES30.GL_TEXTURE_CUBE_MAP_NEGATIVE_X,
            GLES30.GL_TEXTURE_CUBE_MAP_POSITIVE_Y,
            GLES30.GL_TEXTURE_CUBE_MAP_NEGATIVE_Y,
            GLES30.GL_TEXTURE_CUBE_MAP_POSITIVE_Z,
            GLES30.GL_TEXTURE_CUBE_MAP_NEGATIVE_Z
    };

    /**
     * Nomenclatura per eixos, la que generen les eines que exporten pensant en
     * OpenGL.
     */
    public static final String[] NOMS_PER_EIXOS = {
            "posx.png", "negx.png", "posy.png", "negy.png", "posz.png", "negz.png"
    };

    /**
     * Nomenclatura cardinal, la mes habitual als conjunts de cel que es
     * descarreguen.
     *
     * COMPTE AMB LA PARELLA front/back: no hi ha acord entre conjunts. Uns
     * anomenen "front" la cara del +Z (l'eix) i altres la del -Z (cap on mira
     * la camera per defecte a OpenGL). Si el cel es veu be pels costats pero el
     * davant i el darrere estan intercanviats, nomes cal girar aquests dos
     * noms de lloc en aquesta llista.
     */
    public static final String[] NOMS_CARDINALS = {
            "right.jpg", "left.jpg", "top.jpg", "bottom.jpg", "front.jpg", "back.jpg"
    };

    /**
     * Carrega les sis cares a resolucio completa.
     *
     * @param carpeta   Carpeta dins d'assets (ex. "textures/cel").
     * @param nomsCares Noms dels fitxers en l'ordre +X, -X, +Y, -Y, +Z, -Z.
     */
    public TexturaCubemap(AssetManager assets, String carpeta, String[] nomsCares) {
        this(assets, carpeta, nomsCares, 0);
    }

    /**
     * Carrega les sis cares, reduint-les si passen d'una mida.
     *
     * @param midaMaxima Costat maxim en pixels, o 0 per deixar-les senceres.
     *
     * Val la pena limitar-ho: un cubemap de sis cares de 2048 ocupa uns 96 MB
     * de memoria de GPU, i prop de 130 amb la cadena de mipmaps. A 1024 baixa a
     * una quarta part i per a un cel la diferencia es gairebe invisible, perque
     * sempre es mira de lluny i mai se n'ampliïn els detalls.
     */
    public TexturaCubemap(AssetManager assets, String carpeta, String[] nomsCares,
                          int midaMaxima) {
        super();

        if (nomsCares.length != OBJECTIUS_CARES.length) {
            throw new IllegalArgumentException("Un cubemap necessita exactament "
                    + OBJECTIUS_CARES.length + " cares, i se n'han donat "
                    + nomsCares.length + ".");
        }

        // TODO (5/14): carregar les sis cares i configurar el cubemap.
        //
        //   Tens enllaca() i desenllaca() de la classe base, i
        //   Textura2D.descodifica(assets, ruta, midaMaxima) per llegir cada
        //   imatge amb la reduccio ja aplicada.
        //
        //   a) Enllaca el cubemap i recorre les sis cares. La ruta de cada una
        //      es carpeta + "/" + nomsCares[i].
        //
        //   b) Puja cada bitmap amb GLUtils.texImage2D(). El PRIMER parametre
        //      no es GL_TEXTURE_CUBE_MAP: es la cara concreta, que tens a
        //      OBJECTIUS_CARES[i]. Les cares s'omplen d'una en una.
        //
        //   c) VALIDA les imatges abans de pujar-les, perque GL no et dira res:
        //        - Han de ser QUADRADES.
        //        - Totes sis han de fer LA MATEIXA MIDA.
        //      Un cubemap amb cares desiguals no es valid i la carrega falla
        //      sense explicacio. Llenca una excepcio que digui quin fitxer i
        //      quines mides.
        //
        //   d) Crida bitmap.recycle() DINS del bucle, no al final. Amb sis
        //      cares de 1024 la diferencia es tenir un bitmap viu a memoria o
        //      sis: 4 MB contra 24.
        //
        //   e) Genera els mipmaps, aquesta vegada amb GL_TEXTURE_CUBE_MAP com a
        //      objectiu, i configura els filtres com a una textura 2D.
        //
        //   f) L'EMBOLCALL HA DE SER GL_CLAMP_TO_EDGE, no GL_REPEAT, i als TRES
        //      eixos: S, T i tambe R, perque la coordenada d'un cubemap te tres
        //      components.
        //
        //      Amb GL_REPEAT, el filtratge de les vores de cada cara aniria a
        //      buscar texels al costat OPOSAT de la mateixa imatge, i veuries
        //      una linia a cada aresta del cub. Es un dels pocs defectes que es
        //      reconeix a l'instant quan ja l'has vist un cop.
        //
        //   g) Desenllaca i escriu al Logcat quantes cares has carregat i de
        //      quina mida: es la teva comprovacio d'aquesta etapa.
        //
        //   UNA COSA QUE NO HAS DE FER: invertir la coordenada V. A les
        //   textures 2D ho fem (mira INVERTEIX_V al carregador d'OBJ) perque el
        //   conveni dels fitxers OBJ i el de GLUtils.texImage2D() estan al
        //   reves l'un de l'altre. Els cubemaps tenen el seu propi conveni
        //   d'orientacio per cara, i els conjunts de cel es publiquen ja
        //   preparats per a aquest conveni. Si els inverteixes, cada cara queda
        //   emmirallada i les costures no encaixen.

        throw new UnsupportedOperationException("TODO (5/14): constructor de TexturaCubemap");
    }

    @Override
    protected int getObjectiu() {
        return GLES30.GL_TEXTURE_CUBE_MAP;
    }
}
