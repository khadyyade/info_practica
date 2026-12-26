package com.example.skeleton.corba;

/**
 * Operacions amb vectors de 3 components guardats com a float[3].
 *
 * Totes escriuen el resultat en un vector de sortida que es passa per
 * parametre, en lloc de retornar-ne un de nou. Aixo es deliberat: s'executen
 * diverses vegades per fotograma, i crear objectes al fil de render acaba
 * provocant pauses del recol-lector d'escombraries, que es veuen com a
 * estrebades.
 *
 * El vector de sortida pot ser el mateix que un dels d'entrada.
 */
public final class Vectors {

    private Vectors() {
    }

    public static float escalar(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    public static float longitud(float[] v) {
        return (float) Math.sqrt(escalar(v, v));
    }

    /**
     * Normalitza v. Si es practicament zero, el deixa tal qual: dividir-lo
     * donaria infinits o NaN, que s'escamparien per tots els calculs que en
     * depenen. Qui crida ha de saber que el resultat pot no ser unitari.
     */
    public static void normalitza(float[] v) {
        float l = longitud(v);
        if (l > 1e-6f) {
            v[0] /= l;
            v[1] /= l;
            v[2] /= l;
        }
    }

    /** sortida = a x b */
    public static void vectorial(float[] a, float[] b, float[] sortida) {
        float x = a[1] * b[2] - a[2] * b[1];
        float y = a[2] * b[0] - a[0] * b[2];
        float z = a[0] * b[1] - a[1] * b[0];
        sortida[0] = x;
        sortida[1] = y;
        sortida[2] = z;
    }

    public static void copia(float[] origen, float[] desti) {
        desti[0] = origen[0];
        desti[1] = origen[1];
        desti[2] = origen[2];
    }

    /** sortida = a * fa + b * fb */
    public static void combina(float[] a, float fa, float[] b, float fb, float[] sortida) {
        sortida[0] = a[0] * fa + b[0] * fb;
        sortida[1] = a[1] * fa + b[1] * fb;
        sortida[2] = a[2] * fa + b[2] * fb;
    }

    /** Distancia entre dos punts. */
    public static float distancia(float[] a, float[] b) {
        float dx = a[0] - b[0];
        float dy = a[1] - b[1];
        float dz = a[2] - b[2];
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static boolean esFinit(float[] v) {
        return !Float.isNaN(v[0]) && !Float.isNaN(v[1]) && !Float.isNaN(v[2])
                && !Float.isInfinite(v[0]) && !Float.isInfinite(v[1]) && !Float.isInfinite(v[2]);
    }
}
