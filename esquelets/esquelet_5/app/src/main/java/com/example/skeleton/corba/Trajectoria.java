package com.example.skeleton.corba;

/**
 * Un vehicle que recorre una corba: on es i com esta orientat.
 *
 * Tota la dificultat esta en l'orientacio. Un vehicle necessita tres vectors
 * unitaris i perpendiculars: endavant, amunt i dreta. L'endavant es facil, es
 * la tangent de la corba. L'amunt es el problema, i hi ha dues respostes:
 *
 * MODE FRENET: el triedre de Frenet-Serret, la resposta "de llibre".
 *
 *     T = p' normalitzada                     (tangent)
 *     N = part de p'' perpendicular a T       (normal: cap a on es corba)
 *     B = T x N                               (binormal)
 *
 *   Amb B com a amunt, en un revolt pla a l'esquerra el vehicle va dret. Pero:
 *
 *     - A la RECTA, p'' es zero i N no existeix: la base es degenera i el
 *       vehicle s'aplana fins a desapareixer.
 *     - A la XICANA, la corba passa de girar a l'esquerra a girar a la dreta.
 *       N canvia de costat, B s'inverteix i el vehicle es posa de cap per avall.
 *     - Als TURONS, la corba es corba cap avall: N apunta a terra, B queda en
 *       horitzontal i el vehicle va de costat.
 *     - A cada PUNT DE CONTROL, p'' fa un salt (vegeu CorbaCatmullRom) i la
 *       base dona una sacsejada.
 *
 *   Frenet descriu la GEOMETRIA de la corba. Un vehicle necessita una cosa
 *   diferent: un amunt que sigui l'amunt de la pista.
 *
 * MODE JOC: el que fan els videojocs.
 *
 *     - L'endavant es la tangent, com abans.
 *     - L'amunt NO surt de la corba: surt d'una referencia, l'amunt del mon, i
 *       dos productes vectorials el fan perpendicular a l'endavant. Es
 *       exactament el que fa setLookAtM() amb la camera. No fa servir la segona
 *       derivada en cap moment.
 *     - La inclinacio als revolts s'afegeix a part, com un angle, a partir de
 *       la velocitat a que gira la direccio d'avanc. I aquest angle es
 *       SUAVITZA en el temps, cosa que absorbeix els salts de curvatura de
 *       Catmull-Rom.
 *
 *   L'amunt del mon falla si el vehicle va en vertical (un looping). Aleshores
 *   es fa servir com a referencia l'amunt del fotograma ANTERIOR, i es corregeix
 *   a cada pas perque torni a ser perpendicular a la tangent nova: es el
 *   "transport parallel", el que fa servir Blender amb l'opcio "Minimum".
 */
public class Trajectoria {

    public enum ModeBase {FRENET, JOC}

    /**
     * Gravetat en unitats d'escena per segon al quadrat. Decideix quant
     * s'inclina el vehicle per una mateixa velocitat de gir.
     */
    private static final float GRAVETAT = 9.8f;

    /** Inclinacio maxima, en radians (45 graus). */
    private static final float INCLINACIO_MAXIMA = (float) Math.toRadians(45.0);

    /**
     * Com de rapid la inclinacio segueix l'objectiu, en 1/segons. Posa-hi 50:
     * la inclinacio seguira la curvatura gairebe sense filtre i veuras el
     * vehicle sacsejar-se a cada punt de control de la corba.
     */
    private static final float RIGIDESA_INCLINACIO = 5.0f;

    private static final float[] AMUNT_MON = {0.0f, 1.0f, 0.0f};

    private final CorbaCatmullRom corba;

    // Distancia recorreguda dins de la volta actual, de 0 a la longitud.
    private float distancia = 0.0f;

    // Estat del mode joc
    private final float[] endavantAnterior = new float[3];
    private boolean hiHaAnterior = false;
    private float inclinacio = 0.0f;

    // Vectors de treball
    private final float[] derivada = new float[3];
    private final float[] segona = new float[3];
    private final float[] gir = new float[3];
    private final float[] aux = new float[3];

    public Trajectoria(CorbaCatmullRom corba) {
        this.corba = corba;
    }

    public CorbaCatmullRom getCorba() {
        return corba;
    }

    public float getDistancia() {
        return distancia;
    }

    /** Avanca una distancia sobre la corba (normalment velocitat * dt). */
    public void avanca(float d) {
        distancia = (distancia + d) % corba.getLongitud();
    }

    /**
     * Posicio i base del vehicle al punt actual.
     *
     * @param velocitat Unitats per segon; la fa servir la inclinacio.
     * @param dt        Segons des del fotograma anterior.
     */
    public void calculaBase(ModeBase mode, float velocitat, float dt,
                            float[] posicio, float[] dreta,
                            float[] amunt, float[] endavant) {

        float u = corba.parametrePerDistancia(distancia);

        corba.posicio(u, posicio);
        corba.derivada(u, derivada);

        Vectors.copia(derivada, endavant);
        Vectors.normalitza(endavant);

        if (mode == ModeBase.FRENET) {
            baseFrenet(u, endavant, dreta, amunt);
            hiHaAnterior = false;
        } else {
            baseJoc(velocitat, dt, endavant, dreta, amunt);
        }
    }

    /**
     * El triedre de Frenet-Serret tal qual, sense cap proteccio. S'ha de fer
     * malament a proposit: es per veure com falla.
     */
    private void baseFrenet(float u, float[] endavant, float[] dreta, float[] amunt) {

        // TODO (7/14): el triedre de Frenet-Serret.
        //
        //   'endavant' ja es T, la tangent unitaria. Et falten N i B:
        //
        //      N = la part de p'' PERPENDICULAR a T, normalitzada
        //      B = T x N
        //
        //   a) Demana la segona derivada a la corba. Treu-li la component
        //      paral-lela a T (el mateix Gram-Schmidt del TODO 11 del
        //      laboratori 4) i normalitza el que queda: aixo es N.
        //
        //      Per que no fer servir p'' directament? Perque amb una corba
        //      que no es recorre a rapidesa constant (i Catmull-Rom no ho
        //      fa), p'' te una part al llarg de T que nomes diu "aqui
        //      accelero" i no "aqui giro".
        //
        //   b) B fa d'AMUNT del vehicle, i la dreta ha de completar una base
        //      dextrogira amb endavant i amunt. Quin producte vectorial, i en
        //      quin ordre? Comprova-ho amb els eixos del mon: si endavant es
        //      -Z i amunt es +Y, la dreta ha de sortir +X.
        //
        //   NO PROTEGEIXIS RES. Ni la normalitzacio d'un vector nul ni els
        //   canvis de signe. L'objectiu d'aquest TODO es VEURE on i per que
        //   falla Frenet; la solucio es el TODO 8.
        //
        //   COM HO COMPROVES: toca el HUD per passar a mode Frenet (la icona
        //   es tenyeix). Mira la nau a la recta, a la xicana i als turons, i
        //   llegeix els avisos de "Base FRENET incorrecta" al Logcat. Has de
        //   saber explicar QUE passa a cada un dels tres llocs i per que. Es
        //   pregunta d'examen.
        //
        //   Substitueix la crida provisional a baseFixa().

        baseFixa(endavant, dreta, amunt);
    }

    /**
     * La base que fan servir els jocs: amunt de referencia mes inclinacio
     * suavitzada.
     */
    private void baseJoc(float velocitat, float dt,
                         float[] endavant, float[] dreta, float[] amunt) {

        // TODO (8/14): la base sense inclinar, sense segona derivada.
        //
        //   Vols una base amb:
        //     - endavant: la tangent, que ja tens;
        //     - amunt: TAN A PROP COM SIGUI POSSIBLE de AMUNT_MON, pero
        //       perpendicular a endavant;
        //     - dreta: perpendicular a totes dues.
        //
        //   No pots fer servir AMUNT_MON tal qual com a amunt: a les pujades
        //   no es perpendicular a la tangent i la base quedaria obliqua (el
        //   model sortiria deformat). Pero el pots fer servir de REFERENCIA.
        //
        //   Ja has resolt aquest problema exacte un altre cop: es el que fa
        //   Matrix.setLookAtM() amb el vector "up" que li passes, que tampoc
        //   no cal que sigui perpendicular a la direccio de mirada. Amb dos
        //   productes vectorials n'hi ha prou. L'ordre importa (comprova'l
        //   amb els eixos del mon, com al TODO 7), i un dels resultats s'ha de
        //   normalitzar. Quin, i per que l'altre no?
        //
        //   Quan falla aquesta construccio? (Pista: quan es el producte
        //   vectorial zero?) Al nostre circuit no passa mai, pero al
        //   README hi ha la pregunta.
        //
        //   COM HO COMPROVES: en mode joc, la nau ha d'anar sempre dreta:
        //   tambe a la recta, a la xicana i als turons, i el Logcat no ha de
        //   dir res. Encara no s'inclina als revolts: aixo es el TODO 9.
        //
        //   Substitueix la crida provisional a baseFixa(). El gir de despres
        //   ja esta fet i no l'has de tocar.

        baseFixa(endavant, dreta, amunt);

        float angle = calculaInclinacio(velocitat, dt, endavant, amunt);

        // Girar dreta i amunt al voltant de l'endavant. Amb angle positiu
        // (revolt a l'esquerra) l'amunt s'inclina cap a l'esquerra, es a dir,
        // cap a -dreta: cap a l'interior del revolt.
        float c = (float) Math.cos(angle);
        float s = (float) Math.sin(angle);

        Vectors.copia(amunt, aux);
        Vectors.combina(aux, c, dreta, -s, amunt);
        Vectors.combina(dreta, c, aux, s, dreta);
    }

    /**
     * Angle d'inclinacio als revolts, en radians. Positiu quan el vehicle gira
     * a l'esquerra.
     *
     * @param endavant Direccio d'avanc d'aquest fotograma.
     * @param amunt    Amunt SENSE inclinar d'aquest fotograma.
     */
    private float calculaInclinacio(float velocitat, float dt,
                                    float[] endavant, float[] amunt) {

        // TODO (9/14): el peralt.
        //
        //   LA FISICA. Un vehicle que gira a velocitat v sobre un revolt de
        //   radi r te una acceleracio cap a l'interior de v^2 / r. Perque no
        //   derrapi, s'inclina fins que la suma d'aquesta acceleracio i la
        //   gravetat li quedi "cap avall" respecte d'ell mateix:
        //
        //       tan(angle) = (v^2 / r) / g
        //
        //   EL PROBLEMA. No tens r. El pots treure de la curvatura, que surt
        //   de... la segona derivada. I acabem de veure al TODO 7 que la
        //   segona derivada de Catmull-Rom salta a cada punt de control.
        //
        //   EL QUE FAN ELS JOCS. No pregunten a la corba com es corba: miren
        //   quant ha GIRAT la direccio d'avanc des del fotograma anterior.
        //   Aixo es una velocitat angular w (radians per segon), i v^2 / r es
        //   pot escriure en funcio de v i w (com? v = w r).
        //
        //   a) Guarda la direccio d'avanc a 'endavantAnterior' per al
        //      fotograma seguent. El primer fotograma (hiHaAnterior) no te
        //      anterior: aleshores w = 0.
        //
        //   b) Calcula w AMB SIGNE: positiu si gira a l'esquerra, negatiu a
        //      la dreta. Pista: que val, i cap a on apunta, el producte
        //      vectorial de dues direccions unitaries separades un angle
        //      petit? Quin vector de la base te diu "esquerra o dreta"?
        //
        //   c) Calcula l'angle objectiu amb la formula de dalt i limita'l a
        //      +-INCLINACIO_MAXIMA. Sense limit, una corba tancada a turbo
        //      posa el vehicle gairebe de costat.
        //
        //   d) No el retornis directament: SUAVITZA'L cap a l'objectiu, amb
        //      el camp 'inclinacio' com a estat:
        //
        //          inclinacio += (objectiu - inclinacio) * factor
        //
        //      amb factor = CameraSeguiment.factorEsmorteiment(
        //      RIGIDESA_INCLINACIO, dt).
        //
        //      Aquest metode es el TODO 10 i encara retorna 1, es a dir,
        //      encara NO suavitza. Millor: aixi veuras que passa sense. Fixa't
        //      en la nau just quan la linia del circuit canvia de color (un
        //      punt de control): dona una sacsejada. w tambe salta als punts
        //      de control, perque es la curvatura per la velocitat i la
        //      curvatura de Catmull-Rom es discontinua. Quan facis el TODO 10,
        //      torna-ho a mirar: el suavitzat es el que s'empassa els salts.
        //
        //   Fixa't que no fas servir la segona derivada ENLLOC.
        //
        //   COM HO COMPROVES: en mode joc la nau s'inclina cap a l'INTERIOR
        //   dels revolts, mes com mes rapid va (prova el turbo), torna a
        //   posar-se dreta a la recta i a la xicana passa d'un costat a
        //   l'altre sense cops.
        //
        //   Provisionalment, sense inclinacio.

        return 0.0f;
    }

    /** Base provisional: la del mon, sense girar. La nau es mou pero no gira. */
    private static void baseFixa(float[] endavant, float[] dreta, float[] amunt) {
        endavant[0] = 0.0f;
        endavant[1] = 0.0f;
        endavant[2] = -1.0f;
        Vectors.copia(AMUNT_MON, amunt);
        dreta[0] = 1.0f;
        dreta[1] = 0.0f;
        dreta[2] = 0.0f;
    }

    /**
     * Comprova que la base sigui ortonormal i sense NaN.
     *
     * @return null si es correcta, o una descripcio del problema.
     */
    public static String comprovaBase(float[] dreta, float[] amunt, float[] endavant) {
        if (!Vectors.esFinit(dreta) || !Vectors.esFinit(amunt) || !Vectors.esFinit(endavant)) {
            return "conte NaN o infinit";
        }

        final float tolerancia = 1e-3f;

        if (Math.abs(Vectors.longitud(dreta) - 1.0f) > tolerancia
                || Math.abs(Vectors.longitud(amunt) - 1.0f) > tolerancia
                || Math.abs(Vectors.longitud(endavant) - 1.0f) > tolerancia) {
            return "algun vector no es unitari (degenerada)";
        }

        if (Math.abs(Vectors.escalar(dreta, amunt)) > tolerancia
                || Math.abs(Vectors.escalar(dreta, endavant)) > tolerancia
                || Math.abs(Vectors.escalar(amunt, endavant)) > tolerancia) {
            return "els vectors no son perpendiculars";
        }

        return null;
    }
}
