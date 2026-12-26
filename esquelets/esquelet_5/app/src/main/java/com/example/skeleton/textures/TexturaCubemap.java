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

        enllaca();

        int costat = 0;

        for (int i = 0; i < OBJECTIUS_CARES.length; i++) {
            String ruta = carpeta + "/" + nomsCares[i];
            Bitmap bitmap = Textura2D.descodifica(assets, ruta, midaMaxima);

            if (bitmap.getWidth() != bitmap.getHeight()) {
                int amplada = bitmap.getWidth();
                int alcada = bitmap.getHeight();
                bitmap.recycle();
                throw new RuntimeException("Les cares d'un cubemap han de ser quadrades: "
                        + ruta + " fa " + amplada + "x" + alcada);
            }

            // Totes les cares han de mesurar igual: GL no admet un cubemap amb
            // cares de mides diferents i la carrega fallaria sense dir per que.
            if (i == 0) {
                costat = bitmap.getWidth();
            } else if (bitmap.getWidth() != costat) {
                int mida = bitmap.getWidth();
                bitmap.recycle();
                throw new RuntimeException("Totes les cares han de fer la mateixa mida: "
                        + ruta + " fa " + mida + " i les anteriors " + costat);
            }

            GLUtils.texImage2D(OBJECTIUS_CARES[i], 0, bitmap, 0);

            // Es recicla cara a cara, no al final: aixi nomes hi ha un bitmap
            // viu a memoria alhora en lloc de sis.
            bitmap.recycle();
        }

        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_CUBE_MAP);

        GLES30.glTexParameteri(GLES30.GL_TEXTURE_CUBE_MAP, GLES30.GL_TEXTURE_MIN_FILTER,
                GLES30.GL_LINEAR_MIPMAP_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_CUBE_MAP, GLES30.GL_TEXTURE_MAG_FILTER,
                GLES30.GL_LINEAR);

        // Imprescindible per no veure una linia a cada aresta del cub.
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_CUBE_MAP,
                GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_CUBE_MAP,
                GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_CUBE_MAP,
                GLES30.GL_TEXTURE_WRAP_R, GLES30.GL_CLAMP_TO_EDGE);

        desenllaca();

        registra("Cubemap carregat: " + carpeta + " (6 cares de " + costat + "x" + costat
                + ", " + (costat * costat * 6 * 4 / (1024 * 1024)) + " MB a la GPU)");
    }

    @Override
    protected int getObjectiu() {
        return GLES30.GL_TEXTURE_CUBE_MAP;
    }
}
