package com.shield.utils;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Ejecuta consultas a la base de datos fuera del hilo de la interfaz,
 * para que la ventana no se congele mientras se espera a MySQL.
 * El resultado (o el error) se entrega de vuelta en el hilo de JavaFX.
 */
public final class Segundoplano {

    private static final ExecutorService HILOS = Executors.newFixedThreadPool(2, tarea -> {
        Thread t = new Thread(tarea, "shield-segundo-plano");
        t.setDaemon(true); // no impide cerrar la aplicación
        return t;
    });

    private Segundoplano() {
    }

    public static <T> void ejecutar(Callable<T> trabajo, Consumer<T> alTerminar, Consumer<Throwable> alFallar) {
        HILOS.execute(() -> {
            try {
                T resultado = trabajo.call();
                Platform.runLater(() -> alTerminar.accept(resultado));
            } catch (Throwable e) {
                Platform.runLater(() -> alFallar.accept(e));
            }
        });
    }
}
