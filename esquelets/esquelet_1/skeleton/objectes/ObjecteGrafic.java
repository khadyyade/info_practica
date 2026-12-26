package com.example.skeleton.objectes;

import com.example.skeleton.shaders.GestorShaders;
import com.example.skeleton.shaders.ProgramaShader;
import com.example.skeleton.shaders.TipusShader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * Classe base per a qualsevol objecte dibuixable de l'escena.
 *
 * Centralitza tota la gestio dels buffers de GPU (VAO, VBO i EBO): cada objecte
 * te els seus propis, de manera que dibuixar-lo nomes requereix enllacar el VAO.
 * Les subclasses nomes han de proporcionar les dades de vertexs i d'indexs i
 * dir amb quin shader volen pintar-se.
 *
 * IMPORTANT: el constructor NO fa cap crida a OpenGL, nomes guarda les dades en
 * memoria. El context EGL encara no existeix quan es construeix l'objecte.
 * Totes les crides GL estan a inicialitza(), draw() i allibera(), que s'han
 * d'executar des del fil de render (GLThread).
 */
public abstract class ObjecteGrafic {

    protected static final int FLOAT_SIZE = 4; // 4 bytes per float
    protected static final int SHORT_SIZE = 2; // 2 bytes per short

    // Dades en memoria client (RAM). Es pugen a la GPU a inicialitza().
    private final float[] vertices;
    private final short[] indices;

    // Etiqueta del shader desitjat. Es resol una sola vegada a inicialitza(),
    // no a cada fotograma: triar el shader es cosa de la construccio de
    // l'objecte, no del dibuix.
    private final TipusShader tipusShader;

    // Programa ja resolt. Es compartit: aquest objecte no el crea ni el destrueix.
    protected ProgramaShader programa;

    // Handles/IDs dels objectes de buffer a la GPU.
    // Son arrays d'un element perque les funcions glGen* escriuen el resultat
    // dins d'un array que els proporciones.
    private final int[] vaoId = new int[1];
    private final int[] vboId = new int[1];
    private final int[] eboId = new int[1];

    /**
     * @param tipusShader Etiqueta del shader amb que es dibuixara aquest objecte.
     * @param vertices    Vertexs entrellacats segons la disposicio de configuraAtributs().
     * @param indices     Indexs que defineixen els triangles.
     */
    protected ObjecteGrafic(TipusShader tipusShader, float[] vertices, short[] indices) {
        this.tipusShader = tipusShader;
        this.vertices = vertices;
        this.indices = indices;
    }

    /**
     * Resol el shader i crea el VAO, el VBO i l'EBO amb les dades. Cal cridar-la
     * des del fil GL, un cop el context EGL existeix (des de onSurfaceCreated).
     *
     * @param gestor Biblioteca de shaders ja carregada, d'on s'obte el programa.
     */
    public void inicialitza(GestorShaders gestor) {

        // TODO (3/7): pujar la geometria a la GPU.
        //
        //   a) Resol l'etiqueta del shader una sola vegada i guarda la
        //      referencia al camp "programa". Pensa per que es fa aqui i no
        //      dins de draw().
        //
        //   b) Obte els buffers natius amb creaBufferVertexs() i
        //      creaBufferIndexs(), que ja estan implementats mes avall.
        //
        //   c) Genera els identificadors: glGenVertexArrays() per al VAO i
        //      glGenBuffers() per al VBO i l'EBO.
        //
        //   d) Enllaca el VAO. A partir d'aquest moment, i nomes a partir
        //      d'aquest moment, queda registrada la configuracio que facis.
        //
        //   e) Enllaca el VBO a GL_ARRAY_BUFFER i puja-hi les dades dels
        //      vertexs amb glBufferData(). La mida en bytes la tens a
        //      getBytesVertexs(). Usa GL_STATIC_DRAW: les dades no canviaran.
        //
        //   f) Fes el mateix amb l'EBO a GL_ELEMENT_ARRAY_BUFFER i
        //      getBytesIndexs().
        //
        //   g) Crida configuraAtributs() per descriure com s'ha de llegir el VBO.
        //
        //   h) Desenllaca el VAO per evitar modificar-lo sense voler.
        //
        //   ATENCIO a l'ordre dels passos (c) a (h): el binding de
        //   GL_ELEMENT_ARRAY_BUFFER forma part de l'estat del VAO, mentre que
        //   el de GL_ARRAY_BUFFER no. Si t'equivoques d'ordre, no dibuixaras
        //   res i OpenGL no et dira per que.

        throw new UnsupportedOperationException("TODO (3/7): inicialitza()");
    }

    /**
     * Descriu la disposicio dels atributs dins del VBO.
     *
     * Les subclasses amb una altra disposicio (per exemple amb coordenades de
     * textura) nomes han de sobreescriure aquest metode.
     */
    protected void configuraAtributs() {

        // TODO (4/7): descriure la disposicio dels vertexs dins del VBO.
        //
        //   Els vertexs estan ENTRELLACATS: cada vertex guarda primer la seva
        //   posicio i tot seguit el seu color, un darrere l'altre dins del
        //   mateix buffer. Mira l'array VERTEXS de Rectangle per veure-ho.
        //
        //   Per a cada atribut has de cridar:
        //     - glVertexAttribPointer(location, mida, tipus, normalitzat,
        //                             stride, offset)
        //     - glEnableVertexAttribArray(location)
        //
        //   Les "location" han de coincidir amb els layout(location = N) que
        //   declara vertex_color.ver. Obre el fitxer i comprova-ho.
        //
        //   Calcula tu mateix, en BYTES:
        //     - el stride: quants bytes hi ha des de l'inici d'un vertex fins
        //       a l'inici del seguent.
        //     - l'offset de cada atribut: quants bytes des de l'inici del
        //       vertex fins on comenca aquell atribut.
        //
        //   Un error aqui no dona pantalla negra, dona geometria deformada.
        //   Es el cas facil de depurar: si veus una forma estranya pero la veus,
        //   el problema es en aquests numeros.

        throw new UnsupportedOperationException("TODO (4/7): configuraAtributs()");
    }

    /**
     * Dibuixa l'objecte.
     */
    public void draw() {

        // TODO (5/7): dibuixar l'objecte.
        //
        //   a) Activa el programa shader.
        //
        //   b) Enllaca el VAO. Aixo restaura d'un sol cop tota la configuracio
        //      de VBO, EBO i punters d'atributs que vas fer a inicialitza().
        //
        //   c) Dibuixa amb glDrawElements(GL_TRIANGLES, compte, tipus, offset).
        //      - "compte" es el nombre d'INDEXS a processar: tens
        //        getNombreIndexs().
        //      - "tipus" ha de correspondre al tipus de l'array d'indexs.
        //      - l'ultim parametre NO es el buffer d'indexs: es un
        //        desplacament en bytes dins de l'EBO que el VAO acaba de
        //        restaurar. Compte, perque hi ha una sobrecarrega de
        //        glDrawElements() que accepta un Buffer de Java i que
        //        IGNORARIA el teu EBO: compilaria i dibuixaria el mateix,
        //        pero llegint de la RAM a cada fotograma.
        //
        //   d) Desenllaca el VAO.

        throw new UnsupportedOperationException("TODO (5/7): draw()");
    }

    /**
     * Allibera els buffers de GPU d'aquest objecte. Cal cridar-la des del fil GL.
     */
    public void allibera() {

        // TODO (6/7): esborrar el VAO, el VBO i l'EBO.
        //
        //   Usa glDeleteVertexArrays() i glDeleteBuffers(), i deixa els arrays
        //   d'identificadors a 0 per deixar clar que ja no son valids.
        //
        //   NO toquis el camp "programa": el shader es compartit amb altres
        //   objectes i pertany al GestorShaders. Esborrar-lo aqui trencaria
        //   la resta de l'escena.

        throw new UnsupportedOperationException("TODO (6/7): allibera()");
    }

    // ------------------------------------------------------------------
    // A partir d'aqui tot esta implementat: son utilitats per als TODO.
    // ------------------------------------------------------------------

    /**
     * Copia l'array de vertexs a un buffer natiu, llest per a glBufferData().
     *
     * Cal passar per un buffer natiu perque OpenGL no pot llegir directament
     * d'un array de Java: el recollector de brossa el podria moure de lloc.
     * allocateDirect() reserva memoria fora del heap i nativeOrder() hi posa
     * l'ordre de bytes que espera la GPU d'aquest dispositiu.
     */
    protected final FloatBuffer creaBufferVertexs() {
        FloatBuffer buffer = ByteBuffer.allocateDirect(getBytesVertexs())
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(vertices);
        buffer.position(0); // rebobinem: glBufferData llegeix des de la posicio actual
        return buffer;
    }

    /**
     * Copia l'array d'indexs a un buffer natiu, llest per a glBufferData().
     */
    protected final ShortBuffer creaBufferIndexs() {
        ShortBuffer buffer = ByteBuffer.allocateDirect(getBytesIndexs())
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()
                .put(indices);
        buffer.position(0);
        return buffer;
    }

    /** Mida en bytes que ocupen els vertexs: el que necessita glBufferData(). */
    protected final int getBytesVertexs() {
        return vertices.length * FLOAT_SIZE;
    }

    /** Mida en bytes que ocupen els indexs: el que necessita glBufferData(). */
    protected final int getBytesIndexs() {
        return indices.length * SHORT_SIZE;
    }

    /** Array que conte el handle del VAO d'aquest objecte. */
    protected final int[] getVaoId() {
        return vaoId;
    }

    /** Array que conte el handle del VBO d'aquest objecte. */
    protected final int[] getVboId() {
        return vboId;
    }

    /** Array que conte el handle de l'EBO d'aquest objecte. */
    protected final int[] getEboId() {
        return eboId;
    }

    /** Etiqueta del shader amb que es pinta aquest objecte. */
    public TipusShader getTipusShader() {
        return tipusShader;
    }

    /** Nombre d'indexs, es a dir de vertexs que es processaran en el dibuix. */
    public int getNombreIndexs() {
        return indices.length;
    }
}
