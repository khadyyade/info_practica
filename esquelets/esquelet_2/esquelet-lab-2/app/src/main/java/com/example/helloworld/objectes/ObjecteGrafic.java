package com.example.helloworld.objectes;

import android.opengl.GLES30;
import android.opengl.Matrix;

import com.example.helloworld.shaders.GestorShaders;
import com.example.helloworld.shaders.ProgramaShader;
import com.example.helloworld.shaders.TipusShader;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/**
 * Classe base per a qualsevol objecte dibuixable de l'escena.
 *
 * AQUESTA ES LA TEVA CLASSE DE LA PRACTICA ANTERIOR, AMPLIADA. Les parts
 * marcades amb "LAB 1" son les que ja vas implementar: hi has d'enganxar la
 * teva solucio. Les marcades amb TODO son les noves.
 *
 * Novetats d'aquesta practica:
 *   - Transformacio propia (posicio, rotacio, escala) i la matriu de model
 *     que se'n deriva.
 *   - draw() rep la camera i envia les matrius als uniforms.
 *   - Indexs de 32 bits, perque un model OBJ pot passar de 65535 vertexs.
 *   - preparaDibuix(), un punt d'extensio per a les subclasses amb textura.
 */
public abstract class ObjecteGrafic {

    protected static final int FLOAT_SIZE = 4; // 4 bytes per float
    protected static final int SHORT_SIZE = 2; // 2 bytes per short
    protected static final int INT_SIZE = 4;   // 4 bytes per int

    // Dades en memoria client (RAM). Es pugen a la GPU a inicialitza().
    private final float[] vertices;

    // Els indexs es guarden sempre en int, pero es pugen a la GPU amb l'amplada
    // que indica tipusIndexGL.
    private final int[] indices;
    private final int tipusIndexGL;

    private final TipusShader tipusShader;

    // Programa ja resolt. Es compartit: aquest objecte no el crea ni el destrueix.
    protected ProgramaShader programa;

    // Handles/IDs dels objectes de buffer a la GPU
    private final int[] vaoId = new int[1];
    private final int[] vboId = new int[1];
    private final int[] eboId = new int[1];

    // --- TRANSFORMACIO DE L'OBJECTE (nou en aquesta practica) ---
    private final float[] posicio = {0.0f, 0.0f, 0.0f};
    private final float[] rotacio = {0.0f, 0.0f, 0.0f};
    private float escala = 1.0f;

    private final float[] matriuModel = new float[16];
    private boolean matriuModelValida = false;

    // Localitzacions dels uniforms de matrius, resoltes un sol cop a
    // inicialitza(). Valen -1 si el shader no les declara, i aleshores les
    // crides a glUniformMatrix4fv() s'ignoren silenciosament per especificacio.
    // Aixo permet que un shader sense camera convisqui amb un que si en te,
    // sense cap condicional al codi Java.
    private int locMatriuModel = -1;
    private int locMatriuVistaProjeccio = -1;

    /**
     * Constructor per a geometria petita: indexs de 16 bits. Es el que fan
     * servir Rectangle i Triangle, que no han de canviar.
     */
    protected ObjecteGrafic(TipusShader tipusShader, float[] vertices, short[] indices) {
        this.tipusShader = tipusShader;
        this.vertices = vertices;
        this.tipusIndexGL = GLES30.GL_UNSIGNED_SHORT;

        this.indices = new int[indices.length];
        for (int i = 0; i < indices.length; i++) {
            // & 0xFFFF perque a Java els short son amb signe i els indexs no.
            this.indices[i] = indices[i] & 0xFFFF;
        }
    }

    /**
     * Constructor per a geometria arbitraria: indexs de 32 bits si cal.
     * Es el que fara servir ObjecteObj.
     */
    protected ObjecteGrafic(TipusShader tipusShader, float[] vertices, int[] indices) {
        this.tipusShader = tipusShader;
        this.vertices = vertices;
        this.indices = indices;
        this.tipusIndexGL = triaTipusIndex(indices);
    }

    /**
     * Decideix amb quina amplada s'han de pujar els indexs a la GPU.
     */
    private static int triaTipusIndex(int[] indices) {

        // TODO (8/11): triar entre GL_UNSIGNED_SHORT i GL_UNSIGNED_INT.
        //
        //   GL_UNSIGNED_SHORT nomes pot adrecar fins a l'index 65535. Un model
        //   amb mes vertexs que aixo necessita GL_UNSIGNED_INT, que ocupa el
        //   doble per index.
        //
        //   Recorre els indexs, busca el valor maxim i tria el tipus mes
        //   estret que hi cap. No et limitis a mirar indices.length: el que
        //   importa es el VALOR mes alt, no quants n'hi ha.
        //
        //   Si t'equivoques i tries SHORT per a un model gran, els indexs per
        //   sobre de 65535 es trunquen i veuras triangles disparats cap a
        //   vertexs aleatoris. Es un dels pocs errors de GL que es reconeix de
        //   vista: sembla que el model hagi explotat.

        throw new UnsupportedOperationException("TODO (8/11): triaTipusIndex()");
    }

    /**
     * Resol el shader i els uniforms, i crea el VAO, el VBO i l'EBO.
     */
    public void inicialitza(GestorShaders gestor) {
        // Ja el tenies de la practica anterior:
        this.programa = gestor.get(tipusShader);

        // NOU: resolem les localitzacions dels uniforms de matrius un sol cop.
        // Buscar-les per nom a cada fotograma seria una cerca de cadenes dins
        // del driver.
        this.locMatriuModel = programa.getUniformLocation("uModel");
        this.locMatriuVistaProjeccio = programa.getUniformLocation("uVistaProjeccio");

        // === LAB 1 ===
        // Aqui va la resta del teu inicialitza() de la practica anterior, SENSE
        // CAP CANVI: crear els buffers natius, generar VAO/VBO/EBO, pujar les
        // dades, cridar configuraAtributs() i desenllacar el VAO.
        //
        // Les utilitats que feies servir segueixen existint i amb el mateix
        // nom: creaBufferVertexs(), creaBufferIndexs(), getBytesVertexs() i
        // getBytesIndexs(). L'unica diferencia es que creaBufferIndexs() ara
        // retorna un Buffer generic en lloc d'un ShortBuffer, cosa que a
        // glBufferData() li es indiferent.

        throw new UnsupportedOperationException("LAB 1: enganxa el teu inicialitza()");
    }

    /**
     * Descriu la disposicio dels atributs dins del VBO. La implementacio per
     * defecte correspon a Posicio(vec3) + Color(vec3).
     */
    protected void configuraAtributs() {

        // === LAB 1 ===
        // Aqui va el teu configuraAtributs() de la practica anterior, sense cap
        // canvi: stride de 24 bytes, atribut 0 a l'offset 0 i atribut 1 a
        // l'offset 12.

        throw new UnsupportedOperationException("LAB 1: enganxa el teu configuraAtributs()");
    }

    /**
     * Punt d'extensio que s'executa a cada fotograma, amb el programa shader ja
     * actiu i just abans de la crida de dibuix. Es el lloc per enllacar
     * textures o establir uniforms que canvien per objecte.
     *
     * La implementacio per defecte no fa res: els objectes sense textura no han
     * de fer res aqui. La fara servir ObjecteObj.
     */
    protected void preparaDibuix() {
    }

    /**
     * Dibuixa l'objecte.
     *
     * @param camera Camera des de la qual es mira l'escena. Es passa per
     *               parametre en lloc de guardar-la a cada objecte perque aixi
     *               no hi ha cap copia que es pugui desincronitzar quan la
     *               camera es mou o la pantalla gira.
     */
    public void draw(Camera camera) {

        // === LAB 1 ===
        // 1r) La teva comprovacio d'estat i el programa.use(). Afegeix
        //     "|| programa == null" a la condicio, que ara tambe pot passar.

        // TODO (3/11): enviar les dues matrius al shader.
        //
        //   Amb glUniformMatrix4fv(localitzacio, 1, transpose, matriu, 0):
        //     - uModel: la matriu d'aquest objecte, que tens a getMatriuModel().
        //     - uVistaProjeccio: la de la camera.
        //
        //   Tens les localitzacions a locMatriuModel i locMatriuVistaProjeccio.
        //
        //   El parametre "transpose" ha d'anar a FALSE: android.opengl.Matrix ja
        //   genera les matrius en ordre de columnes, que es el que vol OpenGL.
        //   Posar-lo a true transposa matrius ja correctes i la geometria surt
        //   capgirada, sense cap error.
        //
        //   No facis cap comprovacio de si la localitzacio val -1: la crida ja
        //   s'ignora sola en aquest cas, i es precisament aixo el que permet
        //   que un shader sense matrius no s'immuti.

        // Les textures i els uniforms propis, amb el programa ja actiu.
        preparaDibuix();

        // === LAB 1 ===
        // 2n) Enllacar el VAO, dibuixar i desenllacar.
        //     ATENCIO a un canvi: el tipus d'index ja no es sempre
        //     GL_UNSIGNED_SHORT. Fes servir el camp tipusIndexGL.

        throw new UnsupportedOperationException("TODO (3/11) i LAB 1: draw()");
    }

    /**
     * Allibera els buffers de GPU d'aquest objecte.
     */
    public void allibera() {

        // === LAB 1 ===
        // El teu allibera() de la practica anterior, sense canvis.

        throw new UnsupportedOperationException("LAB 1: enganxa el teu allibera()");
    }

    // ------------------------------------------------------------------
    // Transformacio de l'objecte
    // ------------------------------------------------------------------

    /** Situa l'objecte en coordenades de mon. */
    public ObjecteGrafic setPosicio(float x, float y, float z) {
        posicio[0] = x;
        posicio[1] = y;
        posicio[2] = z;
        matriuModelValida = false;
        return this;
    }

    /**
     * Estableix la rotacio en graus al voltant de cada eix.
     *
     * S'apliquen com a angles d'Euler en l'ordre Y, X, Z. Amb angles d'Euler,
     * l'ordre importa: girar 90 graus en Y i despres en X no dona el mateix
     * que a l'inreves.
     */
    public ObjecteGrafic setRotacio(float grausX, float grausY, float grausZ) {
        rotacio[0] = grausX;
        rotacio[1] = grausY;
        rotacio[2] = grausZ;
        matriuModelValida = false;
        return this;
    }

    /** Escala uniforme en els tres eixos. */
    public ObjecteGrafic setEscala(float factor) {
        this.escala = factor;
        matriuModelValida = false;
        return this;
    }

    /**
     * Matriu de model que correspon a la posicio, rotacio i escala actuals.
     *
     * Observa el patro: no es recalcula a cada fotograma, nomes quan algun dels
     * valors ha canviat. Els setters inval-liden la matriu i aquest metode la
     * reconstrueix si cal.
     */
    protected final float[] getMatriuModel() {
        if (!matriuModelValida) {
            recalculaMatriuModel();
        }
        return matriuModel;
    }

    /**
     * Construeix la matriu de model a partir de posicio, rotacio i escala.
     */
    private void recalculaMatriuModel() {

        // TODO (2/11): construir la matriu de model.
        //
        //   Amb android.opengl.Matrix, sobre el camp matriuModel:
        //     - Matrix.setIdentityM() per començar de zero. Imprescindible:
        //       les funcions seguents MULTIPLIQUEN sobre el que ja hi ha, i si
        //       no neteges, acumularas la transformacio del fotograma anterior.
        //     - Matrix.translateM() amb els valors de "posicio".
        //     - Matrix.rotateM() un cop per eix, amb els graus de "rotacio".
        //       L'eix s'indica amb un vector: (1,0,0) per a X, (0,1,0) per a Y
        //       i (0,0,1) per a Z. Fes-ho en l'ordre Y, X, Z.
        //     - Matrix.scaleM() amb el camp "escala" als tres eixos.
        //
        //   L'ORDRE DE LES CRIDES ES EL NUCLI DE L'EXERCICI. Les crides
        //   s'escriuen en un ordre pero s'apliquen al vertex en l'ordre INVERS.
        //   Vols que el vertex s'escali primer, despres giri i finalment es
        //   desplaci. Pensa en quin ordre les has d'escriure per aconseguir-ho.
        //
        //   Com ho comproves: dona a un objecte una posicio allunyada de
        //   l'origen i una rotacio, i mira si gira sobre si mateix o si orbita
        //   al voltant del centre de la pantalla. Si orbita, tens l'ordre al
        //   revés.
        //
        //   No t'oblidis de posar matriuModelValida a true al final.

        throw new UnsupportedOperationException("TODO (2/11): recalculaMatriuModel()");
    }

    public float[] getPosicio() {
        return posicio;
    }

    public float[] getRotacio() {
        return rotacio;
    }

    public float getEscala() {
        return escala;
    }

    // ------------------------------------------------------------------
    // A partir d'aqui tot esta implementat: son utilitats.
    // ------------------------------------------------------------------

    /**
     * Copia l'array de vertexs a un buffer natiu, llest per a glBufferData().
     */
    protected final FloatBuffer creaBufferVertexs() {
        FloatBuffer buffer = ByteBuffer.allocateDirect(getBytesVertexs())
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(vertices);
        buffer.position(0);
        return buffer;
    }

    /**
     * Copia els indexs a un buffer natiu amb l'amplada que espera la GPU.
     *
     * Retorna un Buffer generic perque pot ser de short o d'int segons el que
     * hagi decidit triaTipusIndex(). A glBufferData() li es indiferent.
     */
    protected final Buffer creaBufferIndexs() {
        ByteBuffer bytes = ByteBuffer.allocateDirect(getBytesIndexs())
                .order(ByteOrder.nativeOrder());

        if (tipusIndexGL == GLES30.GL_UNSIGNED_SHORT) {
            ShortBuffer buffer = bytes.asShortBuffer();
            for (int index : indices) {
                buffer.put((short) index);
            }
            buffer.position(0);
            return buffer;
        }

        IntBuffer buffer = bytes.asIntBuffer();
        buffer.put(indices);
        buffer.position(0);
        return buffer;
    }

    /** Mida en bytes que ocupen els vertexs. */
    protected final int getBytesVertexs() {
        return vertices.length * FLOAT_SIZE;
    }

    /** Mida en bytes que ocupen els indexs, segons l'amplada triada. */
    protected final int getBytesIndexs() {
        return indices.length * (tipusIndexGL == GLES30.GL_UNSIGNED_SHORT ? SHORT_SIZE : INT_SIZE);
    }

    /** Tipus GL dels indexs: GL_UNSIGNED_SHORT o GL_UNSIGNED_INT. */
    protected final int getTipusIndexGL() {
        return tipusIndexGL;
    }

    protected final int[] getVaoId() {
        return vaoId;
    }

    protected final int[] getVboId() {
        return vboId;
    }

    protected final int[] getEboId() {
        return eboId;
    }

    public TipusShader getTipusShader() {
        return tipusShader;
    }

    public int getNombreIndexs() {
        return indices.length;
    }

    public int getNombreTriangles() {
        return indices.length / 3;
    }
}
