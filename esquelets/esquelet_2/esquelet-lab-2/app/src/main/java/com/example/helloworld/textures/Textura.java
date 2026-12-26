package com.example.helloworld.textures;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES30;
import android.opengl.GLUtils;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

/**
 * Textura 2D carregada des d'un fitxer d'imatge de la carpeta assets.
 *
 * El constructor fa crides a OpenGL, de manera que NOMES es pot construir des
 * del fil de render (GLThread) i amb el context EGL ja creat. Es el mateix
 * criteri que ja segueixes amb els VAO i els programes shader.
 */
public class Textura {

    private static final String TAG = "Textura";

    private final int[] idTextura = new int[1];
    private int amplada;
    private int alcada;

    /**
     * Carrega la imatge, la puja a la GPU i configura el filtratge.
     *
     * @param assets AssetManager, obtingut amb context.getAssets().
     * @param ruta   Ruta del fitxer dins d'assets (ex. "textures/escacs.png").
     */
    public Textura(AssetManager assets, String ruta) {
        Bitmap bitmap = descodifica(assets, ruta);
        amplada = bitmap.getWidth();
        alcada = bitmap.getHeight();

        // TODO (9/11): crear la textura i pujar-hi la imatge.
        //
        //   a) glGenTextures() genera l'identificador. Funciona igual que
        //      glGenBuffers(): escriu el resultat dins d'un array que li
        //      proporciones, i tens idTextura preparat. Val 0 si falla.
        //
        //   b) Enllaca la textura a GL_TEXTURE_2D. A partir d'aqui, totes les
        //      crides de configuracio afecten aquesta textura: es el mateix
        //      model d'estat global que ja coneixes dels buffers.
        //
        //   c) GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0) puja el bitmap.
        //      El segon parametre es el nivell de mipmap: 0 es la imatge a
        //      resolucio completa.
        //
        //   d) glGenerateMipmap() construeix tota la cadena de mipmaps a partir
        //      del nivell 0. Son versions progressivament mes petites de la
        //      imatge. Sense elles, un objecte petit a la pantalla mostra un
        //      soroll molt lleig, perque cada pixel acaba mostrejant un texel
        //      gairebe aleatori.
        //
        //   e) Configura els filtres amb glTexParameteri():
        //      - GL_TEXTURE_MIN_FILTER: quan la textura es veu MES PETITA que
        //        la imatge. Tria GL_LINEAR_MIPMAP_LINEAR, que interpola entre
        //        texels i tambe entre dos nivells de mipmap.
        //
        //        ATENCIO: si tries un filtre de minificacio amb mipmap i no has
        //        generat els mipmaps, la textura surt NEGRA i no hi ha cap
        //        error. Es la causa mes habitual de "no em funciona la textura".
        //
        //      - GL_TEXTURE_MAG_FILTER: quan es veu MES GRAN. Aqui els mipmaps
        //        no hi intervenen, nomes pots triar GL_LINEAR o GL_NEAREST.
        //        Prova GL_NEAREST un moment: veuras els texels com a quadrats
        //        nets, cosa que va molt bé per depurar les coordenades.
        //
        //      - GL_TEXTURE_WRAP_S i GL_TEXTURE_WRAP_T: que passa amb
        //        coordenades fora de [0, 1]. GL_REPEAT repeteix la textura,
        //        GL_CLAMP_TO_EDGE estira l'ultim pixel de la vora.
        //
        //   f) Desenllaca la textura, per no deixar estat global enganxat.
        //
        //   g) Crida bitmap.recycle(). La imatge ja viu a la GPU i mantenir-ne
        //      una copia a la RAM no serveix de res. Amb textures grans aixo es
        //      la diferencia entre funcionar i quedar-se sense memoria.

        throw new UnsupportedOperationException("TODO (9/11): constructor de Textura");
    }

    /**
     * JA IMPLEMENTAT: llegeix i descodifica el fitxer d'imatge.
     *
     * inScaled = false evita que Android reescali la imatge segons la densitat
     * de la pantalla. Per a una textura volem els pixels exactes del fitxer.
     */
    private static Bitmap descodifica(AssetManager assets, String ruta) {
        BitmapFactory.Options opcions = new BitmapFactory.Options();
        opcions.inScaled = false;

        try (InputStream is = assets.open(ruta)) {
            Bitmap bitmap = BitmapFactory.decodeStream(is, null, opcions);

            if (bitmap == null) {
                throw new RuntimeException("No s'ha pogut descodificar la imatge: " + ruta);
            }

            return bitmap;
        } catch (IOException e) {
            Log.e(TAG, "No s'ha pogut llegir la textura: " + ruta, e);
            throw new RuntimeException("No s'ha pogut llegir la textura: " + ruta, e);
        }
    }

    /**
     * Enllaca aquesta textura a una unitat de mostreig.
     *
     * Les unitats son ranures numerades: hi pots tenir diverses textures
     * actives alhora i cada sampler del shader apunta a una. Amb una sola
     * textura s'usa sempre la unitat 0.
     *
     * @param unitat Numero d'unitat (0, 1, 2...), no la constant GL_TEXTURE0.
     */
    public void activa(int unitat) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unitat);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, idTextura[0]);
    }

    /** Allibera la textura de la GPU. Cal cridar-la des del fil GL. */
    public void allibera() {
        if (idTextura[0] != 0) {
            GLES30.glDeleteTextures(1, idTextura, 0);
            idTextura[0] = 0;
        }
    }

    public int getId() {
        return idTextura[0];
    }

    public int getAmplada() {
        return amplada;
    }

    public int getAlcada() {
        return alcada;
    }
}
