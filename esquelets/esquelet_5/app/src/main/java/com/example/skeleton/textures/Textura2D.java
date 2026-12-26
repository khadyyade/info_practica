package com.example.skeleton.textures;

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
 */
public class Textura2D extends Textura {

    private final int amplada;
    private final int alcada;

    /**
     * Carrega la imatge, la puja a la GPU i configura el filtratge.
     *
     * @param assets AssetManager, obtingut amb context.getAssets().
     * @param ruta   Ruta del fitxer dins d'assets (ex. "textures/escacs.png").
     */
    public Textura2D(AssetManager assets, String ruta) {
        super();

        Bitmap bitmap = descodifica(assets, ruta);
        amplada = bitmap.getWidth();
        alcada = bitmap.getHeight();

        enllaca();

        // Puja el bitmap al nivell 0 (la imatge a resolucio completa).
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0);

        // Genera automaticament tota la cadena de mipmaps a partir del nivell 0.
        // Sense mipmaps, un objecte petit a la pantalla mostra un soroll molt
        // lleig perque cada pixel mostreja un unic texel gairebe aleatori.
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D);

        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER,
                GLES30.GL_LINEAR_MIPMAP_LINEAR);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER,
                GLES30.GL_LINEAR);

        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT);

        desenllaca();

        // El bitmap ja viu a la GPU: alliberem la copia de la RAM de seguida.
        bitmap.recycle();

        registra("Textura 2D carregada: " + ruta + " (" + amplada + "x" + alcada + ")");
    }

    @Override
    protected int getObjectiu() {
        return GLES30.GL_TEXTURE_2D;
    }

    /**
     * Llegeix i descodifica el fitxer d'imatge.
     *
     * inScaled = false evita que Android reescali la imatge segons la densitat
     * de la pantalla. Per a una textura volem els pixels exactes del fitxer.
     */
    static Bitmap descodifica(AssetManager assets, String ruta) {
        return descodifica(assets, ruta, 0);
    }

    /**
     * Igual que l'anterior, pero reduint la imatge si passa d'una mida.
     *
     * @param midaMaxima Costat maxim en pixels, o 0 per no limitar-la.
     *
     * La reduccio es fa amb inSampleSize, que descarta pixels DURANT la
     * descodificacio. No es el mateix que descodificar sencer i reescalar
     * despres: aixi la imatge gran no arriba a existir mai a memoria. Amb sis
     * cares de 2048 la diferencia es notable.
     *
     * inSampleSize nomes admet potencies de dos: amb valor 2 en surt la meitat,
     * amb 4 una quarta part. Qualsevol altre valor s'arrodoneix a la potencia
     * de dos inferior, de manera que no te sentit calcular-lo d'una altra forma.
     */
    static Bitmap descodifica(AssetManager assets, String ruta, int midaMaxima) {
        BitmapFactory.Options opcions = new BitmapFactory.Options();
        opcions.inScaled = false;

        if (midaMaxima > 0) {
            opcions.inSampleSize = calculaReduccio(assets, ruta, midaMaxima);
        }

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
     * Quina potencia de dos cal per baixar la imatge fins a midaMaxima.
     *
     * Fa una primera passada amb inJustDecodeBounds, que llegeix nomes la
     * capcalera del fitxer i omple les dimensions sense reservar memoria per
     * als pixels. Es l'unica manera de saber com es de gran una imatge abans de
     * decidir com descodificar-la.
     */
    private static int calculaReduccio(AssetManager assets, String ruta, int midaMaxima) {
        BitmapFactory.Options limits = new BitmapFactory.Options();
        limits.inJustDecodeBounds = true;

        try (InputStream is = assets.open(ruta)) {
            BitmapFactory.decodeStream(is, null, limits);
        } catch (IOException e) {
            return 1; // si no es pot mesurar, es descodifica sencera
        }

        int costat = Math.max(limits.outWidth, limits.outHeight);
        int reduccio = 1;

        while (costat / (reduccio * 2) >= midaMaxima) {
            reduccio *= 2;
        }

        return reduccio;
    }

    public int getAmplada() {
        return amplada;
    }

    public int getAlcada() {
        return alcada;
    }
}
