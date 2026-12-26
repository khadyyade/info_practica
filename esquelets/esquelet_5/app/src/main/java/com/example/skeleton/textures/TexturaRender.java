package com.example.skeleton.textures;

import android.opengl.GLES30;

/**
 * Textura 2D BUIDA, pensada per ser el desti d'un render i no una imatge
 * carregada de fitxer.
 *
 * Es reserva la memoria a la GPU sense omplir-la: qui hi escriura els pixels es
 * el pipeline grafic quan s'hi dibuixi a traves d'un BufferFotograma. Despres
 * es mostreja com qualsevol altra textura.
 *
 * Es diferencia de Textura2D en tres decisions, i totes tres son motiu de
 * pantalla negra si es fan com alla:
 *
 *   1. SENSE MIPMAPS. El contingut canvia a cada fotograma; regenerar la cadena
 *      de mipmaps cada cop seria car i no serveix de res, perque el quad de
 *      postprocessat la mostreja a la mateixa resolucio que te. Pero si es deixa
 *      un filtre de minificacio amb mipmap (el per defecte d'OpenGL ho es!), la
 *      textura es considera INCOMPLETA i el sampler retorna negre.
 *
 *   2. CLAMP_TO_EDGE. L'aberracio cromatica mostreja una mica fora de [0,1] a
 *      les vores. Amb REPEAT, la vora esquerra agafaria pixels de la dreta.
 *
 *   3. Mida arbitraria, la de la pantalla. Des d'OpenGL ES 3.0 les textures
 *      que no son potencia de dos no tenen cap restriccio.
 */
public class TexturaRender extends Textura {

    private final int amplada;
    private final int alcada;

    public TexturaRender(int amplada, int alcada) {
        super();

        this.amplada = amplada;
        this.alcada = alcada;

        // TODO (11/14): reservar la textura buida.
        //
        //   a) Enllaca-la (enllaca(), heretat de Textura) i reserva-hi la
        //      memoria amb glTexImage2D(), com feia Textura2D... pero SENSE
        //      DADES: l'ultim parametre, el buffer de pixels, es null. Vol dir
        //      "nomes reserva", i qui hi escriura sera el pipeline quan s'hi
        //      dibuixi a traves del BufferFotograma.
        //
        //      Format intern GL_RGBA8. Encara que no hi hagi dades d'origen,
        //      n'has d'indicar el format i el tipus (GL_RGBA,
        //      GL_UNSIGNED_BYTE), i han de ser compatibles amb l'intern.
        //
        //   b) Filtres i embolcall. Llegeix els punts 1 i 2 del comentari de
        //      la classe i tria'ls. El punt 1 es el que mes pantalles negres
        //      provoca de tota la practica: el filtre de minificacio PER
        //      DEFECTE d'OpenGL fa servir mipmaps.
        //
        //   c) Desenllaca-la.
        //
        //   COM HO COMPROVES: encara no es pot. Es veu al TODO 13.

    }

    @Override
    protected int getObjectiu() {
        return GLES30.GL_TEXTURE_2D;
    }

    public int getAmplada() {
        return amplada;
    }

    public int getAlcada() {
        return alcada;
    }
}
