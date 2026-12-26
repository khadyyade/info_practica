package com.example.skeleton.render;

import android.opengl.GLES30;
import android.util.Log;

import com.example.skeleton.textures.TexturaRender;

/**
 * Frame Buffer Object (FBO): un desti de dibuix fora de pantalla.
 *
 * Normalment tot el que es dibuixa va a parar al framebuffer per defecte, el
 * que l'EGL ha creat per a la finestra i que es veu a la pantalla. Un FBO es un
 * framebuffer alternatiu: mentre esta enllacat, els glClear() i els
 * glDrawElements() escriuen en ELL en lloc de a la pantalla.
 *
 * Un FBO, per si sol, no te memoria: es nomes un conjunt de punts d'enganxada
 * (attachments). Cal penjar-hi:
 *
 *   - Un desti de COLOR. Aqui, una TexturaRender: aixi, un cop dibuixada
 *     l'escena, la podem mostrejar des d'un shader com qualsevol textura.
 *
 *   - Un desti de PROFUNDITAT. Aqui, un renderbuffer: memoria de GPU que es pot
 *     escriure pero no mostrejar. No ens cal llegir la profunditat, nomes que
 *     la prova de profunditat funcioni mentre es dibuixa l'escena.
 *
 * Compte amb el segon punt: el buffer de profunditat que es demana a
 * VistaGL.setEGLConfigChooser() es nomes del framebuffer de la pantalla. Un FBO
 * sense profunditat propia dibuixa sense prova de profunditat, i els objectes
 * es veuen els uns a traves dels altres.
 *
 * Com tots els recursos de GPU, nomes es pot crear i usar des del fil GL.
 */
public class BufferFotograma {

    private static final String TAG = "BufferFotograma";

    private final int[] idFramebuffer = new int[1];
    private final int[] idProfunditat = new int[1];

    private TexturaRender textura;

    private final int amplada;
    private final int alcada;

    /**
     * Crea el FBO amb els seus dos destins de la mida indicada.
     *
     * @throws RuntimeException si el driver no l'accepta com a complet.
     */
    public BufferFotograma(int amplada, int alcada) {
        this.amplada = amplada;
        this.alcada = alcada;

        // TODO (12/14): crear el FBO i penjar-hi els dos destins.
        //
        //   a) DESTI DE COLOR: una TexturaRender de la mida demanada (camp
        //      'textura').
        //
        //   b) DESTI DE PROFUNDITAT: un renderbuffer (camp idProfunditat).
        //      Es genera, s'enllaca a GL_RENDERBUFFER i se li reserva memoria
        //      amb glRenderbufferStorage(), en format GL_DEPTH_COMPONENT16.
        //      Desenllaca'l en acabar.
        //
        //      Per que un renderbuffer i no una altra textura? Llegeix el
        //      comentari de la classe. I per que cal? El buffer de profunditat
        //      que demana VistaGL es nomes de la PANTALLA.
        //
        //   c) EL FRAMEBUFFER: genera'l (camp idFramebuffer), enllaca'l a
        //      GL_FRAMEBUFFER i penja-hi:
        //        - la textura a GL_COLOR_ATTACHMENT0, amb
        //          glFramebufferTexture2D() (l'ultim parametre es el nivell de
        //          mipmap on s'escriu);
        //        - el renderbuffer a GL_DEPTH_ATTACHMENT, amb
        //          glFramebufferRenderbuffer().
        //
        //   d) COMPROVA'L amb glCheckFramebufferStatus() MENTRE encara esta
        //      enllacat. Despres torna a enllacar el framebuffer 0 (la
        //      pantalla) passi el que passi.
        //
        //      Si no es GL_FRAMEBUFFER_COMPLETE, allibera el que has creat i
        //      llanca una RuntimeException amb descriuEstat(). Es l'equivalent
        //      de comprovar la compilacio d'un shader: un FBO incomplet no
        //      dona cap error en dibuixar-hi, nomes una pantalla negra.
        //
        //   e) Si tot va be, escriu al Logcat:
        //
        //          FBO complet: 1080x2400, color RGBA8 + profunditat 16 bits
        //
        //      (amb la mida de la teva pantalla).
        //
        //   COM HO COMPROVES: es veu al TODO 13.

        throw new UnsupportedOperationException("TODO (12/14): BufferFotograma");
    }

    /**
     * Redirigeix tot el dibuix cap a aquest FBO.
     *
     * El viewport NO forma part del framebuffer: es estat global. Si el FBO i
     * la pantalla tenen mides diferents i no s'ajusta, l'escena queda retallada
     * o en un racó. Aqui fan la mateixa mida, pero es una mala costum confiar-hi.
     */
    public void enllaca() {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, idFramebuffer[0]);
        GLES30.glViewport(0, 0, amplada, alcada);
    }

    /**
     * Torna a dibuixar a la pantalla.
     *
     * A Android el framebuffer de la finestra es sempre el 0. En altres
     * plataformes (iOS, per exemple) no ho es, i cal guardar el que hi havia
     * enllacat abans.
     */
    public void desenllaca(int ampladaPantalla, int alcadaPantalla) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
        GLES30.glViewport(0, 0, ampladaPantalla, alcadaPantalla);
    }

    /** La textura on ha quedat l'escena, per mostrejar-la a la passada final. */
    public TexturaRender getTextura() {
        return textura;
    }

    public int getAmplada() {
        return amplada;
    }

    public int getAlcada() {
        return alcada;
    }

    /** Allibera el framebuffer i els seus dos destins. Cal cridar-la des del fil GL. */
    public void allibera() {
        if (idFramebuffer[0] != 0) {
            GLES30.glDeleteFramebuffers(1, idFramebuffer, 0);
            idFramebuffer[0] = 0;
        }

        if (idProfunditat[0] != 0) {
            GLES30.glDeleteRenderbuffers(1, idProfunditat, 0);
            idProfunditat[0] = 0;
        }

        if (textura != null) {
            textura.allibera();
        }
    }

    private static String descriuEstat(int estat) {
        switch (estat) {
            case GLES30.GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT:
                return "algun desti no es valid (format o mida zero)";
            case GLES30.GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT:
                return "no hi ha cap desti enganxat";
            case GLES30.GL_FRAMEBUFFER_INCOMPLETE_DIMENSIONS:
                return "els destins no fan la mateixa mida";
            case GLES30.GL_FRAMEBUFFER_UNSUPPORTED:
                return "el driver no admet aquesta combinacio de formats";
            case GLES30.GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE:
                return "els destins no tenen el mateix nombre de mostres";
            default:
                return "codi 0x" + Integer.toHexString(estat);
        }
    }
}
