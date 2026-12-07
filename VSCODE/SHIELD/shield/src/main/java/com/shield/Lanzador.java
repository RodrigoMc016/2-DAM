package com.shield;

/**
 * Punto de entrada para el ejecutable (.jar con todo dentro / .exe).
 * Es necesario porque una clase que extiende Application no puede ser la principal
 * de un jar sin módulos: JavaFX avisaría de "componentes de JavaFX que faltan".
 */
public final class Lanzador {

    private Lanzador() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
